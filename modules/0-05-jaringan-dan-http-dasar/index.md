---
id: 0-05
title: "Jaringan dan HTTP Dasar"
summary: Mengenal client dan server, IP address dan localhost, port, DNS, request dan response HTTP, serta status code, dengan menjalankan server Java satu berkas dan memanggilnya lewat curl dan browser.
track: 0
level: W
env: any
est_time: 210m
prereqs: [0-03]
status: draft
---

# Jaringan dan HTTP Dasar

Folder modul: `modules/0-05-jaringan-dan-http-dasar/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Terminal, JDK dari modul 0-02, dan `curl`. Tidak perlu Maven atau Docker.
Latihan berada di `~/labs/dasar/0-05`. Lab memakai port `58105` dan `58106`, hanya di komputer itu
sendiri (`127.0.0.1`). Windows memakai WSL2.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Cakupan:** pengantar. TCP, TLS, keep-alive, HTTP/2, dan header cache dibahas di modul 8-01; jangan
dibawa ke sini.

## Persiapan (sekali saja, sebelum K1)

`curl` adalah program terminal untuk mengirim permintaan ke server dan menampilkan jawabannya. Periksa:
```
curl --version
```
Bila muncul `command not found`: di Linux (Ubuntu, Debian) dan WSL2 jalankan `sudo apt install curl`
(TODO(verify): pemasangan tidak dijalankan). macOS sudah menyertakannya (TODO(verify)).

Siapkan server latihan. Ganti `<path-repo>` dengan path folder repo mentoring:
```
mkdir -p ~/labs/dasar/0-05/coba
cd ~/labs/dasar/0-05/coba
cp <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/ServerKampus.java .
javac ServerKampus.java
```
Anda tidak perlu memahami seluruh isi `ServerKampus.java`. Berkas itu sudah lengkap.

## Dua terminal

Mulai K1 Anda memakai dua jendela terminal. **Terminal A** menjalankan server dan akan terus "diam"
selama server hidup. **Terminal B** untuk `curl`. Keduanya berada di `~/labs/dasar/0-05/coba`.

Nyalakan di Terminal A:
```
java ServerKampus
```
Hentikan dengan `Ctrl`+`C`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-client-dan-server.md`, `k2-ip-address-dan-localhost.md`, `k3-port.md`, `k4-dns.md`, `k5-request-dan-response.md`, `k6-status-code.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** satu konsep satu putaran. Jangan menyebutkan isi `aset/rusak.sh` sebelum mentee
mendiagnosis. Berikan path lengkapnya, dan apit dengan tanda kutip bila mengandung spasi.

## Masalah

Anda ingin melihat jadwal ujian lewat ponsel. Jadwalnya disimpan di komputer milik bagian akademik, di
gedung lain. Ponsel Anda harus menemukan komputer itu, meminta jadwalnya, lalu menerima jawaban. Bila
jadwal tidak muncul, Anda ingin tahu bagian mana yang bermasalah, bukan hanya "internetnya error".

**Pertanyaan pemantik:** bila Anda memesan makanan lewat telepon, informasi apa saja yang Anda perlukan
agar pesanan sampai dan dijawab? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 client ──► nama diubah jadi IP address (DNS) ──► pintu (port) di komputer itu ──► server
 client ◄────────────── response: status code + isi ◄──────────────── server
```

Anda akan menjalankan server sendiri di komputer Anda, lalu memanggilnya. Dengan begitu kedua sisi
percakapan terlihat: apa yang dikirim dan apa yang dijawab.

## Catatan mentor
TODO(mentor): cerita saat "situsnya tidak bisa dibuka" dan cara Anda menyempitkan penyebabnya.

## Rujukan
- MDN, gambaran HTTP: https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview
- MDN, status code: https://developer.mozilla.org/en-US/docs/Web/HTTP/Status
- Manual `curl`: https://curl.se/docs/manpage.html
