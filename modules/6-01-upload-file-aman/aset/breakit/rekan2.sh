#!/bin/sh
# Seorang pengguna mengunggah "foto profil". Jalankan dari folder proyek.
mkdir -p contoh
printf '<!doctype html>\n<script>alert(document.cookie)</script>\n' > contoh/foto.html
P="http://localhost:${APP_PORT:-58610}"
URL=$(curl -s -F 'file=@contoh/foto.html;type=image/png' "$P/api/v1/avatar")
echo "URL foto: $URL"
curl -s -i "$P$URL" | grep -ivE '^(Date|Last-Modified|Accept-Ranges)'
