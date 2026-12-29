# Review hasil

Bagian A dijalankan dari `~/labs/deploy-vps/latihan`. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas terisi | `grep -c '^[^#]*____' compose.yaml nginx/default.conf` | `compose.yaml:0` dan `nginx/default.conf:0` |
| Service jalan | `docker compose ps` | `app` dan `proxy` `Up`; hanya `proxy` yang punya port (`127.0.0.1:8620`, `8621`) |
| Restart dan batas | `docker inspect idp-lab-deploy-vps-app-1 idp-lab-deploy-vps-proxy-1 --format '{{.Name}} {{.HostConfig.Memory}} {{.HostConfig.RestartPolicy.Name}}'` | memori `134217728` dan `33554432`, aturan `unless-stopped` (atau `always`) |
| Reverse proxy | `curl http://127.0.0.1:8620/` | `Halo dari aplikasi` |
| Konfigurasi sah | `docker compose exec proxy nginx -t` | `test is successful` |
| HTTPS | `curl --cacert certs/sertifikat.pem --resolve latihan.test:8621:127.0.0.1 https://latihan.test:8621/info` | `X-Forwarded-Proto: https` |
| Penjelasan | `cat catatan.md` | jalur request dan port yang terbuka |

Bagian B (di VPS, hanya bila dikerjakan). TODO(verify): baris berikut belum dijalankan di VPS.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Login root mati | `sudo sshd -T \| grep -E '^(permitrootlogin\|passwordauthentication)'` | keduanya `no` |
| Firewall | `sudo ufw status` | `active`; hanya SSH, 80, 443 |
| Aplikasi tertutup dari luar | `sudo ss -ltn` | 8620 hanya di `127.0.0.1` |
| HTTPS publik | `curl -sS https://DOMAIN_ANDA/` | jawaban aplikasi tanpa error sertifikat |
| Perpanjangan | `sudo certbot certificates` | masa berlaku belum lewat |

Reviewer juga bertanya: mengapa `app` tidak diberi `ports` pada latihan lokal, dan apa yang akan berubah
bila diberi.
