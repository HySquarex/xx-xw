#!/usr/bin/env python3
"""启动真实业务和中心，验证自动远程翻译；--live 使用真实阿里云。"""
import argparse
from contextlib import ExitStack
import hashlib
import json
import os
from pathlib import Path
import socket
import subprocess
import time
import urllib.error
import urllib.request

import verify_translation as center

ROOT = Path(__file__).resolve().parents[1]
RESULTS = []


def request(base, path, headers=None, payload=None, json_response=True, timeout=5):
    """读取 HTTP JSON 或纯文本响应，包含预期的业务错误响应。

    Args:
        base: 本次验证的服务地址。
        path: 请求路径。
        headers: 可选的语言头。
        payload: 可选的 POST JSON 请求体。
        json_response: 是否按 JSON 解析响应，False 时读取文本。
        timeout: HTTP 请求最长等待秒数。
    Returns:
        HTTP 状态、解析后的响应和响应头。
    """
    data = json.dumps(payload, ensure_ascii=False).encode() if payload is not None else None
    req = urllib.request.Request(base + path, data=data,
                                 headers={"Content-Type": "application/json", **(headers or {})})
    try:
        response = urllib.request.urlopen(req, timeout=timeout)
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


def seed_translations(base):
    """将原演示词典作为人工译文测试数据写入真实中心，不在生产代码中保留词典。

    Args:
        base: 翻译中心地址。
    """
    for target, translations in [
        ("en_US", ["Wellness Tea", "Helps maintain health", "Selected product"]),
        ("zh_TW", ["健康茶", "幫助保持健康", "精選商品"]),
    ]:
        for text, translated in zip(["健康茶", "帮助保持健康", "精选商品"], translations):
            center.save(base, text, translated, target=target)


def verify_remote(base, center_base, log_path):
    """验证中心更新可见、收集器去重和不需要翻译时跳过远程请求。

    Args:
        base: 业务服务地址。
        center_base: 翻译中心地址。
        log_path: 业务日志文件路径。
    """
    before = log_path.read_text().count("Remote translation request body=")
    request(base, "/demo/products", {"X-Language": "zh_CN"})
    request(base, "/demo/products/plain", {"X-Language": "en_US"})
    check("简体及无注解接口不调用中心", log_path.read_text().count("Remote translation request body=") == before)
    request(base, "/demo/products", {"X-Language": "en_US"})
    calls = [json.loads(line.split("Remote translation request body=", 1)[1])
             for line in log_path.read_text().splitlines() if "Remote translation request body=" in line]
    check("一个响应仅一次批量调用且文本去重", len(calls) == before + 1 and calls[-1] == {
        "texts": ["健康茶", "帮助保持健康", "精选商品"], "source": "zh_CN", "target": "en_US", "scene": "business.product"})
    center.save(center_base, "健康茶", "Updated Center Tea")
    status, body, _ = request(base, "/demo/products", {"X-Language": "en_US"})
    check("修改中心译文立即影响自动响应", status == 200 and body["data"][0]["name"] == "Updated Center Tea")


def verify_fallback(base):
    """验证中心不可连接时三个响应形态均正常返回原文。

    Args:
        base: 业务服务地址。
    """
    for language in ("en_US", "zh_TW"):
        status, body, _ = request(base, "/demo/products", {"X-Language": language})
        check("中心离线商品响应保留原文 " + language, status == 200 and body["code"] == 0 and
              all(p["name"] == "健康茶" and p["description"] == "帮助保持健康" and p["tags"] == ["精选商品", "精选商品"]
                  for p in body["data"]))
        status, body, _ = request(base, "/demo/products/text", {"X-Language": language})
        check("中心离线CommonResult字符串保留原文 " + language, status == 200 and body["data"] == "帮助保持健康")
        status, body, headers = request(base, "/demo/products/text/raw", {"X-Language": language}, json_response=False)
        check("中心离线裸String保留纯文本 " + language, status == 200 and body == "帮助保持健康"
              and headers.get_content_type() == "text/plain" and headers.get_content_charset() == "utf-8")


def verify_live(base, center_base, center_log):
    """检查真实机器译文自动回填到字段、包装字符串和裸字符串。

    Args:
        base: 业务服务地址。
        center_base: 翻译中心地址。
        center_log: 中心日志路径。
    Returns:
        实际返回的机器译文样例。
    """
    texts = ["健康茶", "帮助保持健康", "精选商品"]
    check("真实翻译前无预置译文", center.query(center_base, texts) == {})
    status, body, _ = request(base, "/demo/products", {"X-Language": "en_US"}, timeout=25)
    translations = center.query(center_base, texts)
    expected = {text: translations.get(hashlib.sha256(text.encode()).hexdigest()) for text in texts}
    check("三个字段真实翻译完成", status == 200 and all(value and value != text for text, value in expected.items()))
    check("嵌套字段列表按真实译文回填", all(p["name"] == expected[texts[0]] and p["description"] == expected[texts[1]]
          and p["tags"] == [expected[texts[2]], expected[texts[2]]] for p in body["data"]))
    check("真实翻译不修改编码价格及外层消息", body["msg"] == "success" and all(p["code"] == "健康茶" and p["price"] == 29.9 for p in body["data"]))
    before = center_log.read_text().count("Aliyun request scene=")
    status, body, _ = request(base, "/demo/products/text", {"X-Language": "en_US"})
    check("CommonResult字符串真实译文回填", status == 200 and body["data"] == expected[texts[1]])
    status, body, headers = request(base, "/demo/products/text/raw", {"X-Language": "en_US"}, json_response=False)
    check("裸String真实译文保持纯文本", status == 200 and body == expected[texts[1]] and headers.get_content_type() == "text/plain")
    request(base, "/demo/products", {"X-Language": "en_US"})
    check("重复响应由中心复用译文不再调用阿里云", center_log.read_text().count("Aliyun request scene=") == before)
    status, body, _ = request(base, "/demo/products", {"X-Language": "zh_CN"})
    check("简体原文不污染且不调用阿里云", status == 200 and body["data"][0]["name"] == "健康茶"
          and center_log.read_text().count("Aliyun request scene=") == before)
    status, body, _ = request(base, "/demo/products/text/raw", {"X-Language": "zh_TW"}, json_response=False, timeout=15)
    traditional = center.query(center_base, [texts[1]], target="zh_TW").get(hashlib.sha256(texts[1].encode()).hexdigest())
    check("繁体真实译文自动回填", status == 200 and bool(traditional) and body == traditional and body != texts[1])
    return {"en_US": expected, "zh_TW": {texts[1]: traditional}}


def main():
    """运行双服务自动响应翻译检查、保存报告，并清理本次进程。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--live", action="store_true", help="真实阿里云检查，正常4次API请求，失败可能重试")
    args = parser.parse_args()
    if args.live and not all(os.environ.get(name) for name in ("ALIBABA_CLOUD_ACCESS_KEY_ID", "ALIBABA_CLOUD_ACCESS_KEY_SECRET")):
        raise RuntimeError("请先加载本机 .run/aliyun.env")
    suffix = "live" if args.live else "offline"
    with ExitStack() as stack:
        center_process, center_base, center_log = center.launch(stack, "translation-server", f"verification-response-center-{suffix}.log", [
            "--study.translation.aliyun.enabled=" + str(args.live).lower()])
        center.wait_ready(center_process, center_base)
        if not args.live:
            seed_translations(center_base)
        process, base, log_path = center.launch(stack, "business-server", f"verification-response-business-{suffix}.log", [
            "--spring.cloud.openfeign.client.config.translation-center.url=" + center_base])
        wait_ready(process, base)
        samples = None
        if args.live:
            samples = verify_live(base, center_base, center_log)
        else:
            verify(base)
            verify_remote(base, center_base, log_path)
        center.stop(center_process)
        verify_fallback(base)
    calls = center_log.read_text().count("Aliyun request scene=")
    check("API调用次数符合本次模式", calls >= 4 if args.live else calls == 0)
    report = {"stage": "4.2", "live": args.live, "passed": len(RESULTS), "api_attempts": calls,
              "samples": samples, "checks": RESULTS}
    (ROOT / f".run/last-response-{suffix}-verification.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
