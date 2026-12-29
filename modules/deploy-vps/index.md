---
id: deploy-vps
title: "Reverse Proxy, Domain, HTTPS, Firewall"
summary: Menyiapkan server sewaan dengan SSH dan user bukan root, menjalankan aplikasi di belakang Nginx, menghubungkan domain, memasang HTTPS, dan membatasi akses dengan firewall.
track: 6
level: W
env: vps
est_time: 360m
prereqs: [docker-dasar, 0-05, 0-06]
status: draft
---

# Reverse Proxy, Domain, HTTPS, Firewall

Folder modul: `modules/deploy-vps/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: vps`. Konsep dan latihan lokal cukup memakai Docker dengan plugin Compose di
laptop (Linux, macOS, atau Windows lewat WSL2), ditambah perintah `ssh`, `ssh-keygen`, dan `curl`.
Bagian akhir tugas mandiri memerlukan VPS milik Anda dan, untuk HTTPS publik, sebuah domain.
Tanpa keduanya, bagian itu ditunda. Versi tool mengacu ke "Versi referensi" di `README.MD`.
TODO(verify): latihan hanya dijalankan di Linux; macOS dan WSL2 belum.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Batas keselamatan:** firewall, SSH server, dan user di latihan lokal hanya diubah **di dalam
container** `vps`, tidak di komputer Anda. Jangan menjalankan perintah `ufw`, `useradd`, atau mengubah
SSH di komputer yang bukan VPS latihan Anda. Jangan menjalankan `prune`. Semua port latihan hanya
dibuka di `127.0.0.1` (8620 sampai 8624).

## Persiapan (sekali saja, sebelum K1)
Ganti `<path-repo>` dengan path repo ini.
```
mkdir -p ~/labs/deploy-vps/vps ~/labs/deploy-vps/latihan/nginx ~/labs/deploy-vps/latihan/certs
cd ~/labs/deploy-vps/vps
cp <path-repo>/modules/deploy-vps/aset/vps-tiruan.Dockerfile .
cp <path-repo>/modules/deploy-vps/aset/vps-web.conf .
cp <path-repo>/modules/deploy-vps/aset/vps-compose.yaml compose.yaml
docker compose up -d --build

cd ~/labs/deploy-vps/latihan
cp <path-repo>/modules/deploy-vps/aset/App.java .
cp <path-repo>/modules/deploy-vps/aset/Dockerfile .
cp <path-repo>/modules/deploy-vps/aset/proxy.Dockerfile .
cp <path-repo>/modules/deploy-vps/aset/compose.kerangka.yaml compose.yaml
cp <path-repo>/modules/deploy-vps/aset/nginx.kerangka.conf nginx/default.conf
```
Folder `vps` berisi **VPS tiruan**: container Linux yang berperan sebagai server sewaan. Folder
`latihan` berisi aplikasi dan reverse proxy. Untuk K3 dan sesudahnya, isi dulu bagian `____` seperti
Bagian A di `lab.md` (mentor menuntun sebatas yang diperlukan konsep itu), lalu
`docker compose up -d --build`. Unduhan pertama beberapa ratus megabyte.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-vps.md`, `k2-ssh-dan-user.md`, `k3-menjalankan-service.md`, `k4-reverse-proxy.md`, `k5-domain-dan-dns.md`, `k6-https.md`, `k7-firewall.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** satu konsep satu putaran. Jangan membuka atau menyebutkan isi `aset/rusak.sh`
dan `aset/latihan-*.dat` sebelum mentee mendiagnosis.

## Masalah

Aplikasi pendaftaran acara himpunan Anda sudah jalan di laptop. Panitia meminta satu alamat yang bisa
dibuka semua peserta, kapan saja, termasuk saat laptop Anda mati. Alamatnya harus mudah diingat, tidak
memunculkan peringatan "tidak aman" di browser, dan tidak gampang dimasuki orang iseng.

**Pertanyaan pemantik:** kalau Anda membuka warung, apa saja yang harus beres supaya orang bisa datang,
menemukan tempatnya, dan barang Anda aman? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 browser ── "daftar.contoh" ──► DNS: "alamatnya 203.0.113.10"
    │
    ▼  HTTPS (port 443)
 ┌────────────────────── VPS ──────────────────────┐
 │ firewall ──► Nginx (reverse proxy) ──► aplikasi │
 │ SSH (port 22) untuk Anda, user bukan root       │
 └─────────────────────────────────────────────────┘
```

Satu server sewaan yang menyala terus menjalankan aplikasi. Nginx menjadi pintu depan, DNS
menerjemahkan nama ke alamat, sertifikat mengamankan sambungan, dan firewall menutup pintu lain.

## Catatan mentor
TODO(mentor): pengalaman deploy pertama, dan kejadian terkunci dari server sendiri.

## Rujukan
- OpenSSH: https://www.openssh.com/manual.html
- Docker Compose, restart policy: https://docs.docker.com/engine/containers/start-containers-automatically/
- Docker dan firewall: https://docs.docker.com/engine/network/packet-filtering-firewalls/
- Nginx reverse proxy: https://docs.nginx.com/nginx/admin-guide/web-server/reverse-proxy/
- systemd service: https://www.freedesktop.org/software/systemd/man/latest/systemd.service.html
- Let's Encrypt: https://letsencrypt.org/how-it-works/
- Certbot: https://eff-certbot.readthedocs.io/
- UFW: https://help.ubuntu.com/community/UFW
