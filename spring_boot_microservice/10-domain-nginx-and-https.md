# 10 --- Domain, Nginx & HTTPS

**Prioritas:** Wajib

## Tujuan

Peserta mampu mengarahkan domain ke VPS dan membuat aplikasi dapat
diakses melalui HTTPS menggunakan Nginx sebagai reverse proxy.

## Teori

  Materi                   Hal yang harus dipahami
  ------------------------ ------------------------------------------
  DNS Records              A, AAAA, CNAME, TTL
  Domain Resolution        Domain menuju public IP
  Nginx                    Web server dan reverse proxy
  Reverse Proxy            Forwarding request ke upstream
  TLS/HTTPS                Certificate, private key, chain
  Certificate Automation   ACME dan renewal
  Proxy Headers            Host, client IP, forwarded protocol
  Network Exposure         Public ports vs internal container ports
  Request Limits           Body size, timeout, buffering dasar

## Praktik

1.  Siapkan domain atau subdomain untuk service.
2.  Buat DNS A record menuju public IP VPS.
3.  Verifikasi DNS resolution.
4.  Instal Nginx di VPS atau gunakan Nginx container dengan desain yang
    konsisten.
5.  Konfigurasikan reverse proxy ke port aplikasi yang hanya di-bind ke
    localhost atau network internal.
6.  Pasang HTTPS menggunakan ACME client seperti Certbot atau metode
    otomatis setara.
7.  Redirect HTTP ke HTTPS.
8.  Verifikasi certificate dan renewal.
9.  Pastikan forwarded headers dikonfigurasi dengan benar di aplikasi
    jika dibutuhkan.

## Kompetensi akhir

Peserta mampu mengakses aplikasi melalui domain dengan HTTPS,
menjelaskan alur DNS dan reverse proxy, serta menjaga port internal
aplikasi/database tidak terbuka ke publik.

## Pertanyaan evaluasi

1.  Apa perbedaan A record dan CNAME?
2.  Apa yang dilakukan reverse proxy?
3.  Mengapa TLS termination sering ditempatkan di Nginx?
4.  Apa fungsi `X-Forwarded-For` dan `X-Forwarded-Proto`?
5.  Mengapa port aplikasi tidak harus dibuka ke publik jika Nginx berada
    di depannya?
6.  Mengapa certificate renewal perlu diuji?
