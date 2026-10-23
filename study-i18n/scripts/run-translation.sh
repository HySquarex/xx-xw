#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
java_command="${JAVA_HOME:+$JAVA_HOME/bin/}java"
jar="translation-server/target/translation-server-1.0-SNAPSHOT.jar"
if [[ ! -f "$jar" ]]; then
  echo "缺少 $jar，请先在 study-i18n 目录运行 mvn package。" >&2
  exit 1
fi
echo "启动内存翻译中心：http://127.0.0.1:${TRANSLATION_PORT:-18083}/translations；Ctrl+C 停止，内存译文随进程退出丢失。"
exec "$java_command" -jar "$jar"
