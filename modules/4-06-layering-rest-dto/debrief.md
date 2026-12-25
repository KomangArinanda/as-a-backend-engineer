# Debrief

## Jelaskan balik
1. Apa tanggung jawab controller, service, repository, dan ke arah mana dependensinya?
2. Kenapa entity tidak keluar dari service? Sebutkan dua kerusakan yang kamu lihat sendiri.
3. Kapan MapStruct membantu, dan kapan pemetaan manual lebih baik?
4. Apa yang dijaga ArchUnit, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sistem tiket bioskop: tambahkan pembatalan tiket lewat aplikasi mobile, dan pekan
  depan lewat file CSV dari mitra. Aturannya: tidak boleh dibatalkan kurang dari satu jam sebelum
  tayang. Entity `Ticket` punya `costPrice` dan relasi ke `Show` yang balik ke daftar tiket. Draf
  rekanmu: controller mengambil `Ticket` dari repository, mengecek jam, menyimpan, lalu
  mengembalikan `Ticket`." Rancang ulang: URL dan metode, status untuk tiap hasil, layer tiap
  logika, bentuk DTO, dan cara menjaganya.
- **Kriteria tuntas:** (1) Kata benda di URL (mis. `POST /tickets/{id}/cancellation` atau
  `PATCH /tickets/{id}`) dengan alasan; `404` tiket tidak ada, `409` atau `422` terlambat.
  (2) Aturan jam di service (atau domain), dipakai API dan impor CSV. (3) Response DTO tanpa
  `costPrice` dan tanpa relasi balik; request tidak menerima status bebas. (4) Aturan ArchUnit
  atau mekanisme setara yang menggagalkan build. (5) Menyebut pengulangan permintaan (batal dua
  kali) atau balapan dua permintaan (3-07). TODO(mentor): bobot tiap poin dan batas "cukup".
