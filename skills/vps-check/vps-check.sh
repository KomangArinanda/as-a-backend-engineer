#!/usr/bin/env bash
# Read-only VPS audit. Tidak mengubah apa pun. Bisa dijalankan tanpa root;
# beberapa pemeriksaan memberi info lebih banyak bila dijalankan dengan sudo.
have() { command -v "$1" >/dev/null 2>&1; }
sec()  { printf '\n[%s]\n' "$1"; }
warn() { printf 'WARN  %s\n' "$1"; }
ok()   { printf 'ok    %s\n' "$1"; }

sec OS
if [ -r /etc/os-release ]; then . /etc/os-release; echo "$PRETTY_NAME"; fi
uname -r; uptime

sec CPU
have nproc && echo "vCPU: $(nproc)"

sec MEMORI
if have free; then
  free -m
  total=$(free -m | awk '/^Mem:/{print $2}'); avail=$(free -m | awk '/^Mem:/{print $7}')
  [ -n "$total" ] && [ "$total" -gt 0 ] && {
    pct=$((avail * 100 / total))
    [ "$pct" -lt 10 ] && warn "memori tersedia ${pct}%" || ok "memori tersedia ${pct}%"; }
  st=$(free -m | awk '/^Swap:/{print $2}'); su=$(free -m | awk '/^Swap:/{print $3}')
  if [ "${st:-0}" -gt 0 ]; then
    [ $((su * 100 / st)) -gt 50 ] && warn "swap terpakai $((su * 100 / st))%" || ok "swap normal"
  else echo "swap: tidak ada"; fi
fi

sec DISK
if have df; then
  df -h --output=target,size,used,pcent -x tmpfs -x devtmpfs 2>/dev/null || df -h
  df -P -x tmpfs -x devtmpfs 2>/dev/null | awk 'NR>1{gsub("%","",$5); if ($5+0>80) print "WARN  disk "$6" terpakai "$5"%"}'
fi

sec PORT
if have ss; then
  ss -tuln | awk 'NR==1 || /LISTEN|UNCONN/'
  ss -tuln | awk '/LISTEN/ && $5 ~ /^(0\.0\.0\.0|\[::\]|\*):(5432|6379|3306|27017)$/ {print "WARN  port database terbuka ke publik: "$5}'
else echo "ss tidak tersedia"; fi

sec SYSTEMD
if have systemctl; then
  n=$(systemctl --failed --no-legend 2>/dev/null | wc -l | tr -d ' ')
  [ "$n" -gt 0 ] && { warn "$n unit gagal"; systemctl --failed --no-legend; } || ok "tidak ada unit gagal"
fi

sec DOCKER
if have docker; then
  docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}' 2>&1 | head -20
  docker ps -a --filter status=exited --format '{{.Names}}' 2>/dev/null | head -5 | sed 's/^/WARN  container berhenti: /'
else echo "docker belum terpasang"; fi

sec UPDATE
if have apt; then
  n=$(apt list --upgradable 2>/dev/null | grep -c upgradable)
  [ "$n" -gt 0 ] && warn "$n paket bisa diperbarui" || ok "paket mutakhir"
  [ -f /var/run/reboot-required ] && warn "reboot diperlukan"
fi

sec SSH
cfg=$(cat /etc/ssh/sshd_config /etc/ssh/sshd_config.d/*.conf 2>/dev/null)
echo "$cfg" | grep -Ei '^\s*(PasswordAuthentication|PermitRootLogin|Port)\b' || echo "(default)"
echo "$cfg" | grep -Eiq '^\s*PasswordAuthentication\s+yes' && warn "login password SSH aktif"
echo "$cfg" | grep -Eiq '^\s*PermitRootLogin\s+(yes|without-password|prohibit-password)' && warn "login root via SSH masih diizinkan"

sec FIREWALL
if have ufw; then (ufw status 2>/dev/null || sudo -n ufw status 2>/dev/null || echo "butuh sudo untuk membaca status ufw") | head -15
else echo "ufw tidak terpasang"; fi

echo; echo "Selesai. Hanya membaca, tidak ada perubahan."
