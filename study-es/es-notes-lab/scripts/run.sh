#!/usr/bin/env bash
set -euo pipefail
task_project_dir="$(cd "$(dirname "$0")/.." && pwd)"
cd "$task_project_dir"
set -a
source .env
set +a
exec mvn spring-boot:run
