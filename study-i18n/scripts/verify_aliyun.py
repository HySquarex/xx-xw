#!/usr/bin/env python3
"""显式使用环境凭据进行少量真实翻译，再检查内存命中；会调用计费 API。"""
import hashlib
import json
import os
from pathlib import Path
import socket
import subprocess

import verify_translation as shared


def main():
    """验证三个真实语言方向与命中行为，保存结果并停止本次服务进程。"""
    for name in ("ALIBABA_CLOUD_ACCESS_KEY_ID", "ALIBABA_CLOUD_ACCESS_KEY_SECRET"):
        if not os.environ.get(name):
            raise RuntimeError("请先加载本机 .run/aliyun.env；缺少 " + name)
    jar = shared.ROOT / "translation-server/target/translation-server-1.0-SNAPSHOT.jar"
    if not jar.exists():
        raise FileNotFoundError("请先执行 mvn package")
    run = shared.ROOT / ".run"
    run.mkdir(exist_ok=True)
    log_path = run / "verification-aliyun.log"
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
    samples = []
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        port = listener.getsockname()[1]
    with log_path.open("w") as log:
        process = subprocess.Popen([java, "-jar", str(jar), "--server.port=" + str(port),
                                    "--study.translation.aliyun.enabled=true"],
                                   cwd=shared.ROOT, stdout=log, stderr=subprocess.STDOUT)
        try:
            base = f"http://127.0.0.1:{port}"
            shared.wait_ready(process, base)
            for source, target, text in [("zh_CN", "en_US", "欢迎使用翻译服务"),
                                         ("zh_CN", "zh_TW", "软件开发与数据处理"),
                                         ("en_US", "zh_CN", "Welcome to the translation service")]:
                context = {"source": source, "target": target, "scene": "verification.aliyun"}
                payload = {**context, "texts": [text, text]}
                key = hashlib.sha256(text.encode()).hexdigest()
                shared.check("真实翻译前无预置结果 " + target, shared.query(base, [text], **context) == {})
                status, body = shared.request(base, "/translations/translate", payload, timeout=15)
                translations = body.get("data", {}).get("translations", {})
                translated = translations.get(key)
                shared.check("真实翻译成功 " + source + " -> " + target,
                             status == 200 and body["code"] == 0 and bool(translated) and translated != text)
                shared.check("真实译文已写入内存 " + target,
                             shared.query(base, [text], **context) == translations)
                calls_before = log_path.read_text().count("Aliyun request scene=")
                status, cached = shared.request(base, "/translations/translate", payload, timeout=15)
                shared.check("再次翻译复用结果且不请求阿里云 " + target,
                             status == 200 and cached == body and
                             log_path.read_text().count("Aliyun request scene=") == calls_before)
                samples.append({**context, "text": text, "translation": translated})
            shared.save(base, "人工译文优先", "Manual translation", scene="verification.aliyun")
            calls_before = log_path.read_text().count("Aliyun request scene=")
            status, body = shared.request(base, "/translations/translate", {
                **shared.BASE, "scene": "verification.aliyun", "texts": ["人工译文优先"]})
            shared.check("人工译文不请求阿里云", status == 200 and
                         body["data"]["translations"] == {
                             hashlib.sha256("人工译文优先".encode()).hexdigest(): "Manual translation"} and
                         log_path.read_text().count("Aliyun request scene=") == calls_before)
        finally:
            shared.stop(process)
    log_text = log_path.read_text()
    shared.check("日志未包含访问凭据", all(os.environ[name] not in log_text for name in
                 ("ALIBABA_CLOUD_ACCESS_KEY_ID", "ALIBABA_CLOUD_ACCESS_KEY_SECRET")))
    report = {"stage": "3.2", "real_api": True, "passed": len(shared.RESULTS),
              "api_attempts": log_text.count("Aliyun request scene="),
              "samples": samples, "checks": shared.RESULTS}
    (run / "last-aliyun-verification.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
