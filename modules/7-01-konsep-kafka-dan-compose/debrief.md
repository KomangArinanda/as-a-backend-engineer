# Debrief

## Jelaskan balik
1. Apa bedanya log dan antrean, dan apa yang terjadi pada pesan setelah dibaca?
2. Kenapa urutan hanya dijamin per partisi, dan apa peran key?
3. Apa beda `listeners` dan `advertised.listeners`, dan kenapa bootstrap bisa berhasil sementara
   `send()` gagal?
4. Setting apa yang harus kamu atur untuk node KRaft tunggal, dan apa yang rusak kalau salah?
5. Apa isi satu ADR, dan kapan sebuah ADR dianggap salah?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim membuat layanan notifikasi baru. Mereka menjalankannya di Compose yang
  sama dengan Kafka, tetapi mengisi `bootstrap.servers=localhost:59092`. Hasilnya timeout saat
  mengirim. Di staging, broker harus bisa diakses dari dalam cluster Docker dan dari laptop
  developer lewat VPN dengan nama `kafka.staging.internal`. Mereka juga bertanya: untuk menyimpan
  status job pengiriman SMS yang mau dicoba ulang maksimal tiga kali, Kafka atau RabbitMQ?"
  Jelaskan penyebab timeout, rancang listener staging, dan beri rekomendasi broker beserta
  syaratnya.
- **Kriteria tuntas:** (1) Dari container, `localhost` adalah container itu sendiri, jadi alamat
  bootstrap harus `kafka:9092`. Aplikasi di host memakai `localhost:59092`. (2) Rancangan: dua
  listener bernama dengan alamat advertised yang berbeda (nama di jaringan Docker, nama DNS untuk
  VPN), `inter.broker.listener.name` pada yang internal, protokol dari `listener.security.
  protocol.map`. Menyebut bahwa alamat bootstrap bukan alamat yang akan dipakai sesudahnya.
  (3) Rekomendasi didasarkan pada kebutuhan: retry terbatas, TTL, dan prioritas cenderung ke
  queue, replay dan fan-out cenderung ke log. Jawaban yang menyebut pengorbanan dan syaratnya
  cukup. (4) Menyebut bahwa data uji butuh bukti (diukur), bukan slogan. TODO(mentor): bobot tiap
  poin dan batas "cukup".
