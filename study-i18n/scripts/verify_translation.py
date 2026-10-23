#!/usr/bin/env python3
"""启动独立翻译中心，验证人工译文维护、查询隔离和输入边界，结束后停止进程。"""
import hashlib
import json
import os
from pathlib import Path
import socket
import subprocess
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
RESULTS = []
TEXT = "健康茶"
BASE = {"source": "zh_CN", "target": "en_US", "scene": "business.product"}


def request(base, path, payload, method="POST", language="en_US", timeout=5):
    """调用翻译中心并读取统一响应，包括预期的输入错误。

    Args:
        base: 当前进程地址。
        path: 接口路径。
        payload: JSON 请求内容。
        method: HTTP 请求方法。
        language: 错误文案语言，与正文中的源语言和目标语言独立。
        timeout: 请求最长等待秒数。
    Returns:
        HTTP 状态和 JSON 响应。
    """
    req = urllib.request.Request(base + path, data=json.dumps(payload, ensure_ascii=False).encode(), method=method,
                                 headers={"Content-Type": "application/json", "X-Language": language})
    try:
        response = urllib.request.urlopen(req, timeout=timeout)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, json.load(response)


def check(name, condition):
    """记录验收结果，失败时中止。

    Args:
        name: 验收项名称。
        condition: 实际是否符合预期。
    """
    if not condition:
        raise AssertionError(name)
    RESULTS.append(name)
    print("PASS", name, flush=True)


def query(base, texts, **context):
    """查询指定上下文中的译文。

    Args:
        base: 当前进程地址。
        texts: 原文列表。
        context: 覆盖默认源语言、目标语言和场景。
    Returns:
        原文哈希到译文的映射。
    """
    status, body = request(base, "/translations/query", {**BASE, **context, "texts": texts})
    if status != 200 or body["code"] != 0:
        raise AssertionError(body)
    return body["data"]["translations"]


def save(base, text, translation, **context):
    """录入或覆盖译文并验证返回值。

    Args:
        base: 当前进程地址。
        text: 原文。
        translation: 译文。
        context: 覆盖默认语言及场景。
    """
    payload = {**BASE, **context, "text": text, "translation": translation}
    status, body = request(base, "/translations", payload, method="PUT")
    if status != 200 or body["code"] != 0 or body["data"] != payload:
        raise AssertionError(body)


def verify(base):
    """验证维护、隔离、批量结果和输入边界。

    Args:
        base: 当前进程地址。
    """
    key = hashlib.sha256(TEXT.encode()).hexdigest()
    check("初始无译文，返回空映射", query(base, [TEXT]) == {})
    for target, translation in [("en_US", "Wellness Tea"), ("zh_TW", "養生茶"), ("zh_CN", "养生茶")]:
        save(base, TEXT, translation, target=target)
        check("录入与目标语言隔离 " + target, query(base, [TEXT], target=target) == {key: translation})
    check("批量去重与缺失译文省略", query(base, [TEXT, "未录入", TEXT]) == {key: "Wellness Tea"})
    save(base, TEXT, "Updated Tea")
    check("同键更新立即生效", query(base, [TEXT]) == {key: "Updated Tea"})
    check("更新不影响其他目标语言", query(base, [TEXT], target="zh_TW") == {key: "養生茶"})
    save(base, TEXT, "Updated Tea")
    check("相同内容重复保存结果一致", query(base, [TEXT]) == {key: "Updated Tea"})
    check("未录入场景不会回退其他场景", query(base, [TEXT], scene="business.order") == {})
    save(base, TEXT, "Order Tea", scene="business.order")
    check("同原文不同场景隔离", query(base, [TEXT], scene="business.order") == {key: "Order Tea"}
          and query(base, [TEXT]) == {key: "Updated Tea"})
    check("未录入源语言不会回退", query(base, [TEXT], source="en_US") == {})
    for source, translation in [("en_US", "English source"), ("zh_TW", "Traditional source")]:
        save(base, TEXT, translation, source=source)
        check("源语言隔离 " + source, query(base, [TEXT], source=source) == {key: translation}
              and query(base, [TEXT]) == {key: "Updated Tea"})
    spaced = " 健康茶 "
    save(base, spaced, "With spaces")
    check("原文哈希不自动裁剪空格", query(base, [TEXT, spaced]) == {
        key: "Updated Tea", hashlib.sha256(spaced.encode()).hexdigest(): "With spaces"})
    escaped = '引号"与换行\n茶'
    save(base, escaped, 'Quoted "tea"\nline')
    check("UTF-8 哈希与特殊字符原样保存", query(base, [escaped]) == {
        hashlib.sha256(escaped.encode()).hexdigest(): 'Quoted "tea"\nline'})
    status, body = request(base, "/translations/query", {**BASE, "texts": [TEXT]}, language="zh_TW")
    check("请求头语言不覆盖正文目标语言", status == 200 and body["data"]["translations"] == {key: "Updated Tea"})

    for name, payload, expected in [
        ("翻译接口优先复用已有译文", {**BASE, "texts": [TEXT, TEXT]}, {key: "Updated Tea"}),
        ("供应商关闭时保留命中项", {**BASE, "texts": [TEXT, "未录入"]}, {key: "Updated Tea"}),
        ("供应商关闭时缺失项省略", {**BASE, "texts": ["未录入"]}, {}),
        ("同语言直接返回原文", {**BASE, "source": "en_US", "texts": ["Hello", "Hello"]},
         {hashlib.sha256(b"Hello").hexdigest(): "Hello"}),
    ]:
        status, body = request(base, "/translations/translate", payload)
        check(name, status == 200 and body["code"] == 0 and body["data"]["translations"] == expected)
    check("关闭供应商不会写入虚构译文", query(base, ["未录入"]) == {})
    for field, value in [("texts", []), ("texts", [" "]), ("target", "ja_JP"), ("scene", "")]:
        status, body = request(base, "/translations/translate", {**BASE, "texts": [TEXT], field: value})
        check("翻译接口边界 " + field, status == 400 and body["code"] == 400)

    valid_save = {**BASE, "text": TEXT, "translation": "Valid"}
    for field, value in [("text", " "), ("text", None), ("translation", ""), ("translation", None),
                         ("scene", " "), ("source", None), ("source", "de_DE"),
                         ("target", None), ("target", "ja_JP"), ("target", "en-US")]:
        status, body = request(base, "/translations", {**valid_save, field: value}, method="PUT")
        check("录入边界 " + field + "=" + str(value), status == 400 and body["code"] == 400)
    check("非法更新不覆盖原译文", query(base, [TEXT]) == {key: "Updated Tea"})
    for field, value in [("texts", []), ("texts", None), ("texts", [" "]), ("texts", [None]),
                         ("scene", ""), ("source", "de_DE"), ("target", "ja_JP")]:
        status, body = request(base, "/translations/query", {**BASE, "texts": [TEXT], field: value})
        check("查询边界 " + field + "=" + str(value), status == 400 and body["code"] == 400)
    for language, message in [("en_US", "Translation is required"), ("zh_CN", "译文不能为空"),
                              ("zh_TW", "譯文不能為空")]:
        status, body = request(base, "/translations", {**valid_save, "translation": ""},
                               method="PUT", language=language)
        check("中心参数校验国际化 " + language, status == 400 and body["msg"] == message)


def wait_ready(process, base):
    """通过无副作用的批量查询等待服务启动。

    Args:
        process: 当前启动的子进程。
        base: 就绪探测地址。
    """
    deadline = time.monotonic() + 40
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise RuntimeError("启动失败，检查 .run/verification-translation-server.log")
        try:
            query(base, ["就绪检查"])
            return
        except (OSError, ValueError):
            time.sleep(0.2)
    raise TimeoutError("翻译中心启动超时")


def stop(process):
    """停止本脚本启动的服务。

    Args:
        process: 当前服务子进程。
    """
    process.terminate()
    try:
        process.wait(timeout=8)
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait(timeout=5)


def launch(stack, module, log_name, arguments):
    """启动独立端口服务，并登记退出时的进程清理。

    Args:
        stack: 管理日志文件和进程的资源栈。
        module: 待启动模块。
        log_name: 本次日志文件名。
        arguments: Spring Boot 启动参数。
    Returns:
        子进程、服务地址与日志路径。
    """
    jar = ROOT / module / "target" / (module + "-1.0-SNAPSHOT.jar")
    if not jar.exists():
        raise FileNotFoundError("请先运行 mvn package")
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        port = listener.getsockname()[1]
    run = ROOT / ".run"
    run.mkdir(exist_ok=True)
    log_path = run / log_name
    log = stack.enter_context(log_path.open("w"))
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    process = subprocess.Popen([java, "-jar", str(jar), "--server.port=" + str(port), *arguments],
                               cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
    stack.callback(stop, process)
    return process, f"http://127.0.0.1:{port}", log_path


def main():
    """在临时端口验收中心，再重启验证内存清空，最后保存报告并清理进程。"""
    jar = ROOT / "translation-server/target/translation-server-1.0-SNAPSHOT.jar"
    if not jar.exists():
        raise FileNotFoundError("先在 study-i18n 目录执行 mvn package")
    run = ROOT / ".run"
    run.mkdir(exist_ok=True)
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    with (run / "verification-translation-server.log").open("w") as log:
        for restart in (False, True):
            with socket.socket() as listener:
                listener.bind(("127.0.0.1", 0))
                port = listener.getsockname()[1]
            process = subprocess.Popen([java, "-jar", str(jar), "--server.port=" + str(port),
                                        "--study.translation.aliyun.enabled=false"],
                                       cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
            try:
                base = f"http://127.0.0.1:{port}"
                wait_ready(process, base)
                if restart:
                    check("中心重启后内存译文清空", query(base, [TEXT]) == {})
                else:
                    verify(base)
            finally:
                stop(process)
    report = {"stage": "3.2", "passed": len(RESULTS), "checks": RESULTS}
    (run / "last-translation-verification.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(f"通过 {len(RESULTS)} 项中心验证，本次启动的进程已停止。")


if __name__ == "__main__":
    main()
