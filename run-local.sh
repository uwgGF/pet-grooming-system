#!/bin/bash
# 本机启动脚本
#   口令不写进代码、也不写进命令历史：统一放 config/secrets.properties（该文件不进版本库）
#   首次使用请按 README「本机私密配置」一节创建该文件
set -euo pipefail
cd "$(dirname "$0")"

SECRETS="config/secrets.properties"
if [ ! -f "$SECRETS" ]; then
  echo "缺少 $SECRETS：请创建该文件并写入 db.password 与 keystore.password" >&2
  echo "（格式见 README「本机私密配置」）" >&2
  exit 1
fi

DB_PASSWORD="$(grep -E '^db\.password=' "$SECRETS" | cut -d= -f2-)"
KEYSTORE_PASSWORD="$(grep -E '^keystore\.password=' "$SECRETS" | cut -d= -f2-)"
export DB_PASSWORD KEYSTORE_PASSWORD

JAR="target/pet-grooming-system-1.0.0.jar"
if [ ! -f "$JAR" ]; then
  echo "未找到 $JAR，先执行：./mvnw package -DskipTests" >&2
  exit 1
fi

exec java -jar "$JAR" "$@"
