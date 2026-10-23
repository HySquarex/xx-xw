#!/usr/bin/env python3
"""启动两个真实服务验证 Feign；默认关闭供应商，--live 额外调用一次真实阿里云。"""
import argparse
from contextlib import ExitStack
import hashlib
import json
import os
from pathlib import Path
import socket
import subprocess

import verify as business
import verify_translation as center

PATH = "/demo/translation/remote"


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
    jar = business.ROOT / module / "target" / (module + "-1.0-SNAPSHOT.jar")
    if not jar.exists():
        raise FileNotFoundError("请先运行 mvn package")
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        port = listener.getsockname()[1]
    run = business.ROOT / ".run"
    run.mkdir(exist_ok=True)
    log_path = run / log_name
    log = stack.enter_context(log_path.open("w"))
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    process = subprocess.Popen([java, "-jar", str(jar), "--server.port=" + str(port), *arguments],
                               cwd=business.ROOT, stdout=log, stderr=subprocess.STDOUT)
    stack.callback(center.stop, process)
    return process, f"http://127.0.0.1:{port}", log_path


def verify(base, center_base, log_path, live):
    """检查跨进程译文、请求头、共享校验和可选真实供应商调用。

    Args:
        base: 业务服务地址。
        center_base: 翻译中心地址。
        log_path: 业务端 Feign 调试日志路径。
        live: 是否执行真实 API 检查。
    Returns:
        真实调用的示例响应，普通回归时为 None。
    """
    key = hashlib.sha256(center.TEXT.encode()).hexdigest()
    for target, translation in [("en_US", "Remote English"), ("zh_TW", "遠程繁體"), ("zh_CN", "远程简体")]:
        center.save(center_base, center.TEXT, translation, target=target)
        status, body, _ = business.request(base, PATH, {"X-Language": target}, {
            **center.BASE, "target": target, "texts": [center.TEXT, center.TEXT]})
        business.check("跨进程译文和去重 " + target, status == 200 and body["code"] == 0
                       and body["data"]["translations"] == {key: translation})
    for headers, tag in [({"X-Language": "en_US"}, "en-US"), ({"X-Language": "zh_TW"}, "zh-TW"),
                         ({"X-Language": "zh_CN"}, "zh-CN"), ({"Accept-Language": "en-US,en;q=0.9"}, "en-US"),
                         ({"X-Language": "zh_TW", "Accept-Language": "en-US"}, "zh-TW"),
                         ({"X-Language": "unsupported", "Accept-Language": "en_US"}, "en-US"),
                         ({}, "zh-CN")]:
        offset = log_path.stat().st_size
        status, body, _ = business.request(base, PATH, headers, {**center.BASE, "texts": [center.TEXT]})
        with log_path.open("rb") as log:
            log.seek(offset)
            exchange = log.read().decode().lower()
            outgoing, incoming = exchange.split("<--- http", 1)
        business.check("透传规范 Accept-Language " + str(headers), status == 200
                       and "accept-language: " + tag.lower() in outgoing
                       and "x-language:" not in outgoing
                       and "x-language: " + tag.lower() in incoming)
        business.check("头语言不改变正文目标 " + str(headers), body["data"]["translations"] == {key: "Remote English"})
    if not live:
        status, body, _ = business.request(base, PATH, payload={**center.BASE, "texts": [center.TEXT, "未录入"]})
        business.check("远程缺失项省略且保留命中项", status == 200 and body["data"]["translations"] == {key: "Remote English"})
    for language, message in [("en_US", "Texts must not be empty"), ("zh_CN", "待译文本列表不能为空"),
                              ("zh_TW", "待譯文字清單不能為空")]:
        offset = log_path.stat().st_size
        status, body, _ = business.request(base, PATH, {"X-Language": language}, {**center.BASE, "texts": []})
        business.check("共享校验文案 " + language, status == 400 and body["msg"] == message)
        with log_path.open("rb") as log:
            log.seek(offset)
            business.check("非法请求不发起 Feign " + language, b"Translation Feign request" not in log.read())
    status, body, _ = business.request(base, PATH, payload={**center.BASE, "target": "ja_JP", "texts": [center.TEXT]})
    business.check("拒绝非约定目标语言", status == 400 and body["code"] == 400)
    status, body, _ = business.request(base, "/demo/products", {"X-Language": "en_US"})
    business.check("原商品仍使用演示引擎", status == 200 and body["data"][0]["name"] == "Wellness Tea")
    if live:
        text = "欢迎学习远程翻译"
        payload = {**center.BASE, "scene": "verification.feign", "texts": [text]}
        status, body = center.request(base, PATH, payload, timeout=20)
        translation = body.get("data", {}).get("translations", {}).get(hashlib.sha256(text.encode()).hexdigest())
        business.check("业务到Feign到中心到真实阿里云", status == 200 and body["code"] == 0 and bool(translation) and translation != text)
        business.check("机器译文已保存于中心", center.query(center_base, [text], scene="verification.feign") == body["data"]["translations"])
        return {"text": text, "translation": translation}
    return None


def main():
    """执行回归、保存报告，停止所有本次启动的服务进程。"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--live", action="store_true", help="额外调用真实计费 API，需要加载本机凭据")
    args = parser.parse_args()
    if args.live and not all(os.environ.get(name) for name in ("ALIBABA_CLOUD_ACCESS_KEY_ID", "ALIBABA_CLOUD_ACCESS_KEY_SECRET")):
        raise RuntimeError("请先加载本机 .run/aliyun.env")
    suffix = "live" if args.live else "offline"
    with ExitStack() as stack:
        center_process, center_base, center_log = launch(stack, "translation-server", f"verification-feign-center-{suffix}.log", [
            "--study.translation.aliyun.enabled=" + str(args.live).lower()])
        center.wait_ready(center_process, center_base)
        process, base, log_path = launch(stack, "business-server", f"verification-feign-business-{suffix}.log", [
            "--spring.cloud.openfeign.client.config.translation-center.url=" + center_base,
            "--spring.cloud.openfeign.client.config.translation-center.loggerLevel=full",
            "--logging.level.com.xx.i18n.translation.api.TranslationApi=DEBUG"])
        business.wait_ready(process, base)
        sample = verify(base, center_base, log_path, args.live)
        center.stop(center_process)
        for language, message in [("en_US", "Translation service is temporarily unavailable"),
                                  ("zh_CN", "翻译服务暂时不可用"), ("zh_TW", "翻譯服務暫時不可用")]:
            status, body, _ = business.request(base, PATH, {"X-Language": language}, {**center.BASE, "texts": [center.TEXT]})
            business.check("中心离线返回502 " + language, status == 502 and body["code"] == 502 and body["msg"] == message)
        status, body, _ = business.request(base, "/demo/products/text/raw", {"X-Language": "en_US"}, json_response=False)
        business.check("中心离线不影响原裸String接口", status == 200 and body == "Helps maintain health")
    calls = center_log.read_text().count("Aliyun request scene=")
    business.check("阿里云调用次数符合预期", calls >= 1 if args.live else calls == 0)
    report = {"stage": "4.1", "live": args.live, "passed": len(business.RESULTS), "api_attempts": calls,
              "sample": sample, "checks": business.RESULTS}
    (business.ROOT / f".run/last-feign-{suffix}-verification.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
