# Review hasil

Dijalankan pada `~/labs/track8/8-02` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**
berkas yang sudah disimpan. `N=nginx/conf.d`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Traffic terbagi | `grep '^sebaran' sesudah.txt` | `app1=ya app2=ya` |
| Failover | `grep -E '^(sakit\|mati)' sesudah.txt` | dua baris `gagal=0` |
| `503` dihitung gagal | `grep -h 'proxy_next_upstream' $N/*.conf` | memuat `http_503` |
| Batas waktu koneksi | `grep -h 'proxy_connect_timeout' $N/*.conf` | beberapa detik atau kurang |
| Cache statis | `grep '^statis' sesudah.txt` | `kedua=HIT` |
| Data pribadi aman | `grep '^akun' sesudah.txt` | `salah-orang=0` |
| Aturan gateway | `grep -E '^(header\|admin\|batas)' sesudah.txt` | `dibuang`, `ditimpa`, `404`, `413`, `429` |
| Laporan | `grep -cE '^## (Pembagian\|Kegagalan\|Gateway)' LAPORAN.md` | `3` |

Reviewer juga membaca konfigurasi dan bertanya: `location` mana yang memakai cache dan mengapa hanya itu,
apa yang terjadi pada `POST` bila instance gagal di tengah jalan, dan apa yang terjadi bila Nginx ini sendiri mati.
