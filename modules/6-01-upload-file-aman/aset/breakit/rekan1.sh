#!/bin/sh
# Permintaan yang dikirim "mitra" ke endpoint impor. Jalankan dari folder proyek.
mkdir -p contoh
printf 'server.servlet.context-path=/pemeliharaan\n' > contoh/setelan.txt
curl -s -w '\nstatus %{http_code}\n' -F 'file=@contoh/setelan.txt;filename=../../application.properties' \
  "http://localhost:${APP_PORT:-58610}/api/v1/impor-berkas"
