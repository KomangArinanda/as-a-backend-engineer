#!/bin/sh
# Program latihan: mencatat ke pekerja.log, lalu menunggu sampai diminta berhenti.
cd "$(dirname "$0")" || exit 1
NAMA=${NAMA_PEKERJA:-tanpa-nama}
echo $$ > pekerja.pid
trap 'echo "$NAMA berhenti rapi" >> pekerja.log; exit 0' TERM INT
echo "$NAMA mulai, PID $$" >> pekerja.log
while true; do
  sleep 2 &
  wait $!
done
