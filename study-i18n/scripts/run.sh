#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
java_command="${JAVA_HOME:+$JAVA_HOME/bin/}java"
jar="business-server/target/business-server-1.0-SNAPSHOT.jar"
if [[ ! -f "$jar" ]]; then
  echo "缺少 $jar，请先在 study-i18n 目录运行 mvn package。" >&2
  exit 1
fi
echo "启动第一阶段示例：http://127.0.0.1:${BUSINESS_PORT:-18082}/demo/locale；Ctrl+C 停止。"
exec "$java_command" -jar "$jar"
