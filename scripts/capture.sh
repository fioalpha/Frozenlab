#!/usr/bin/env bash
# Grava um trace do FrozenLab no aparelho conectado e traz para traces/.
# Uso: scripts/capture.sh [segundos]   (padrão: 20)
#
# Durante a gravação, toque nos botões do exercício que você está estudando.
# Depois abra o arquivo em https://ui.perfetto.dev
set -euo pipefail

SECONDS_TO_RECORD="${1:-20}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CONFIG="$ROOT/perfetto/frozenlab.pbtx"
NAME="frozenlab-$(date +%Y%m%d-%H%M%S).perfetto-trace"
DEVICE_PATH="/data/misc/perfetto-traces/$NAME"

mkdir -p "$ROOT/traces"

# Troca a duração da config pela pedida na linha de comando.
sed "s/^duration_ms: .*/duration_ms: $((SECONDS_TO_RECORD * 1000))/" "$CONFIG" |
  adb shell perfetto -c - --txt -o "$DEVICE_PATH"

adb pull "$DEVICE_PATH" "$ROOT/traces/$NAME"
echo "Trace salvo em traces/$NAME — abra em https://ui.perfetto.dev"
