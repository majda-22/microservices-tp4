#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
python3 scripts/prepare.py
set -a
source .env
set +a
mode=${1:-axon}
java_bin="${JAVA21_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}/bin/java"
args=()
if [ "$mode" = memory ];then
 args+=(--spring.profiles.active=memory)
else
 docker compose up -d --wait --wait-timeout 240
 for i in $(seq 1 90);do if curl -fsS --max-time 3 http://localhost:8024/ >/dev/null 2>&1;then break;fi;sleep 2;done
fi
setsid "$java_bin" -XX:ActiveProcessorCount=2 -Xms64m -Xmx320m -jar target/bank-cqrs-1.0.0.jar "${args[@]}" >.runtime/application.log 2>&1 & echo $! >.runtime/application.pid
for i in $(seq 1 120);do if curl -fsS --max-time 5 http://localhost:8484/actuator/health >/dev/null 2>&1;then printf 'CQRS : http://localhost:8484 · profil %s\n' "$mode";exit 0;fi;sleep 2;done
bash stop.sh
exit 1
