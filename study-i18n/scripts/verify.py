#!/usr/bin/env python3
"""启动一个独立业务进程，验证静态文案与第二阶段响应翻译。"""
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


def request(base, path, headers=None, payload=None, json_response=True):
    """读取 HTTP JSON 或纯文本响应，包含预期的业务错误响应。

    Args:
        base: 本次验证的服务地址。
        path: 请求路径。
        headers: 可选的语言头。
        payload: 可选的 POST JSON 请求体。
        json_response: 是否按 JSON 解析响应，False 时读取文本。
    Returns:
        HTTP 状态、解析后的响应和响应头。
    """
    data = json.dumps(payload, ensure_ascii=False).encode() if payload is not None else None
    req = urllib.request.Request(base + path, data=data,
                                 headers={"Content-Type": "application/json", **(headers or {})})
    try:
        response = urllib.request.urlopen(req, timeout=5)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        body = json.load(response) if json_response else response.read().decode(
            response.headers.get_content_charset() or "utf-8")
        return response.status, body, response.headers


def check(name, condition):
    """记录一个验收结果；失败时立即停止。

    Args:
        name: 验收项名称。
        condition: 实际检查结果。
    """
    if not condition:
        raise AssertionError(name)
    RESULTS.append(name)
    print("PASS", name, flush=True)


def wait_ready(process, base):
    """等待本次启动的服务就绪。

    Args:
        process: 本脚本启动的 Java 进程。
        base: 就绪探测地址。
    """
    deadline = time.monotonic() + 40
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise RuntimeError("服务启动失败，检查 .run/verification-business-server.log")
        try:
            status, _, _ = request(base, "/demo/locale")
            if status == 200:
                return
        except (OSError, ValueError):
            pass
        time.sleep(0.2)
    raise TimeoutError("服务启动超时：" + base)


def verify(base):
    """验证语言选择、静态资源、异常、表单校验及响应字段翻译。

    Args:
        base: 本次验证的服务地址。
    """
    status, body, _ = request(base, "/demo/locale")
    check("默认简体中文", status == 200 and body["data"]["language"] == "zh-CN")
    for language, tag, message in [
        ("zh_CN", "zh-CN", "欢迎使用国际化示例"),
        ("en_US", "en-US", "Welcome to the i18n demo"),
        ("zh_TW", "zh-TW", "歡迎使用國際化範例"),
    ]:
        status, body, headers = request(base, "/demo/locale", {"X-Language": language})
        check("语言和静态文案 " + language, status == 200
              and body["data"] == {"language": tag, "message": message}
              and headers["X-Language"] == tag)
    for name, headers, language in [
        ("Accept-Language 回退", {"Accept-Language": "en-US,en;q=0.9"}, "en-US"),
        ("自定义头优先", {"X-Language": "zh_TW", "Accept-Language": "en"}, "zh-TW"),
        ("未知自定义语言回退", {"X-Language": "de", "Accept-Language": "en"}, "en-US"),
        ("未知语言回到中文", {"X-Language": "de"}, "zh-CN"),
        ("已移除语言回到中文", {"X-Language": "ja-JP"}, "zh-CN"),
        ("后续无语言头请求使用中文", {}, "zh-CN"),
    ]:
        status, body, _ = request(base, "/demo/locale", headers)
        check(name, status == 200 and body["data"]["language"] == language)
    for language, error, validation in [
        ("en", "Product 99 does not exist", "Product name is required"),
        ("zh-CN", "商品 99 不存在", "商品名称不能为空"),
        ("zh_TW", "商品 99 不存在", "商品名稱不能為空"),
    ]:
        status, body, _ = request(base, "/demo/error", {"X-Language": language})
        check("业务异常占位参数 " + language, status == 400 and body["code"] == 4001
              and body["msg"] == error and body["msgParams"] == [99])
        status, body, _ = request(base, "/demo/validate", {"X-Language": language}, {"name": ""})
        check("Bean Validation " + language, status == 400 and body["msg"] == validation)
    status, body, _ = request(base, "/demo/validate", {"X-Language": "en"}, {"name": "健康茶"})
    check("有效表单原样返回", status == 200 and body["code"] == 0 and body["data"] == {"name": "健康茶"})

    for language, name, description, tag in [
        ("zh_CN", "健康茶", "帮助保持健康", "精选商品"),
        ("en_US", "Wellness Tea", "Helps maintain health", "Selected product"),
        ("zh_TW", "健康茶", "幫助保持健康", "精選商品"),
    ]:
        status, body, _ = request(base, "/demo/products", {"X-Language": language})
        products = body["data"]
        check("注解字段、列表、共享引用 " + language, status == 200 and len(products) == 2
              and all(p["name"] == name and p["description"] == description
                      and p["tags"] == [tag, tag] for p in products))
        check("未标注字段与响应结构 " + language, body["code"] == 0 and body["msg"] == "success"
              and all(p["id"] == 1 and p["price"] == 29.9 and p["code"] == "健康茶"
                      and p["imageUrl"] == "https://example.invalid/商品图片.png" for p in products))
    _, body, _ = request(base, "/demo/products/plain", {"X-Language": "en_US"})
    check("无接口注解不翻译", body["data"]["name"] == "健康茶" and body["data"]["tags"] == ["精选商品", "精选商品"])
    _, body, _ = request(base, "/demo/products/unknown", {"X-Language": "en_US"})
    check("缺失译文局部回退", body["data"]["name"] == "演示词典未收录的中文"
          and body["data"]["description"] == "Helps maintain health")
    _, body, _ = request(base, "/demo/products")
    check("英文请求后仍返回中文原文", body["data"][0]["name"] == "健康茶")

    for language, expected in [
        ("zh_CN", "帮助保持健康"),
        ("en_US", "Helps maintain health"),
        ("zh_TW", "幫助保持健康"),
    ]:
        status, body, _ = request(base, "/demo/products/text", {"X-Language": language})
        check("CommonResult 字符串 data " + language, status == 200
              and body["data"] == expected and body["code"] == 0 and body["msg"] == "success")
        status, body, headers = request(base, "/demo/products/text/raw", {"X-Language": language},
                                        json_response=False)
        check("裸字符串保持纯文本响应 " + language, status == 200 and body == expected
              and headers.get_content_type() == "text/plain" and headers.get_content_charset() == "utf-8")


def main():
    """启动临时端口上的服务、保存验证结果并清理子进程。"""
    jar = ROOT / "business-server/target/business-server-1.0-SNAPSHOT.jar"
    if not jar.exists():
        raise FileNotFoundError("先在 study-i18n 目录执行 mvn package")
    run = ROOT / ".run"
    run.mkdir(exist_ok=True)
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        port = listener.getsockname()[1]
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    with (run / "verification-business-server.log").open("w") as log:
        process = subprocess.Popen([java, "-jar", str(jar), "--server.port=" + str(port)],
                                   cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
        try:
            base = f"http://127.0.0.1:{port}"
            wait_ready(process, base)
            verify(base)
            report = {"stage": 2, "passed": len(RESULTS), "checks": RESULTS}
            (run / "last-verification.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
        finally:
            process.terminate()
            try:
                process.wait(timeout=8)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=5)
    print(f"通过 {len(RESULTS)} 项验证，本次启动的进程已停止。")


if __name__ == "__main__":
    main()
