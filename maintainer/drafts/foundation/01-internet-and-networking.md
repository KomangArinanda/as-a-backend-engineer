# 01 --- Internet & Networking

**Prioritas:** Wajib

## Tujuan

Peserta memahami apa yang terjadi ketika client mengakses aplikasi
backend melalui internet, dari resolusi domain hingga response diterima
kembali.

## Materi

  Materi                   Hal yang harus dipahami
  ------------------------ --------------------------------------------------
  How the Internet Works   Client-server, ISP, routing, packet
  DNS                      Domain resolution, DNS record, DNS propagation
  HTTP/HTTPS               Request-response, headers, methods, status codes
  TCP/IP                   TCP vs UDP, connection, handshake
  TLS/SSL                  Encryption, certificate, HTTPS
  Networking               IP, port, subnet, firewall, NAT
  Proxy                    Forward proxy, reverse proxy, load balancer
  Browser & Client         Apa yang terjadi ketika user mengakses URL
  API Communication        REST, WebSocket, gRPC, polling

## Kompetensi akhir

Peserta mampu menjelaskan perjalanan sebuah request dari browser/client
ke backend dan kembali lagi, termasuk peran DNS, jaringan, protokol, dan
proxy.

## Praktik yang disarankan

-   Gunakan `curl -v` untuk mengamati request dan response HTTP.
-   Gunakan `dig` atau `nslookup` untuk memeriksa DNS.
-   Amati koneksi menggunakan `ping`, `traceroute`/`tracepath`, dan
    `ss`.
-   Gunakan browser developer tools untuk melihat request, headers,
    status, dan timing.
-   Gambar diagram alur request dari client sampai service backend.

## Pertanyaan evaluasi

1.  Apa yang terjadi setelah user mengetik sebuah URL di browser?
2.  Apa perbedaan DNS resolution dan routing?
3.  Apa perbedaan TCP dan UDP?
4.  Apa fungsi TLS dalam HTTPS?
5.  Apa perbedaan reverse proxy dan load balancer?
6.  Mengapa sebuah API bisa diakses dari satu jaringan tetapi gagal dari
    jaringan lain?
