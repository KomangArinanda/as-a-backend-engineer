#!/usr/bin/env bash
# Mengganti satu instance tanpa mengganggu pengguna.  Pakai: bash deploy.sh <port> <jar>
cd "$(dirname "$0")" || exit 1
. ./alat.sh
set -eo pipefail
PORT=${1:?pakai: bash deploy.sh <port> <jar>}
JAR=${2:?pakai: bash deploy.sh <port> <jar>}
[ -f "$JAR" ] || { echo "jar tidak ada: $JAR"; exit 1; }

echo "[$PORT] 1. keluarkan dari Nginx"
false # TODO 1

echo "[$PORT] 2. minta instance lama berhenti dengan sopan, tunggu sampai selesai"
false # TODO 2

echo "[$PORT] 3. nyalakan versi baru"
mulai "$PORT" "$JAR"

echo "[$PORT] 4. tunggu sampai siap"
false # TODO 3

echo "[$PORT] 5. masukkan lagi ke Nginx"
false # TODO 4

echo "[$PORT] selesai"
