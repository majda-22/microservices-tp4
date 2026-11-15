#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -f .runtime/application.pid ];then
 pid=$(cat .runtime/application.pid);kill "$pid" 2>/dev/null || true
 for i in $(seq 1 30);do
  if ! kill -0 "$pid" 2>/dev/null;then break;fi
  cmd=$(tr '\0' ' ' <"/proc/$pid/cmdline" 2>/dev/null || true)
  [ -n "$cmd" ] || break
  sleep 0.5
 done
 rm -f .runtime/application.pid
fi
if [ -f .env ];then docker compose down;fi
