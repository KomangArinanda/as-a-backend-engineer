# Debrief

## Jelaskan balik
1. Dengan kata sendiri: bagaimana perubahan di primary sampai ke replica?
2. Apa yang ditukar saat memilih sync dibanding async?
3. Bagaimana Anda memutuskan sebuah pembacaan boleh dikirim ke replica?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi pendaftaran klinik memakai satu primary dan satu replica.
  Pasien mendaftar lalu langsung melihat nomor antreannya. Ruang tunggu punya
  layar antrean, dan bagian keuangan menarik laporan bulanan yang berat. Klinik
  tidak boleh kehilangan pendaftaran, tetapi juga tidak boleh berhenti menerima
  pasien bila replica rusak. Rancang pembagian baca, mode replikasi, dan langkah
  saat primary mati.
- **Kriteria tuntas:** (1) Nomor antrean sesudah mendaftar dibaca dari primary.
  (2) Layar antrean dan laporan boleh ke replica dengan lag yang disebut wajar.
  (3) Menyebut pertentangan: sync dengan satu replica menghentikan tulisan bila
  replica mati; memilih async (risiko kehilangan sedikit data) atau menambah
  replica. (4) Failover: matikan atau isolasi primary lama, promote, pindahkan
  aplikasi, buat replica baru. (5) Replica bukan pengganti backup.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Menjelaskan primary, replica, dan streaming replication.
- Menjelaskan beda sync dan async serta membaca lag.
- Memisahkan baca dan tulis di aplikasi dan mengenali masalah read-after-write.
- Melakukan promosi manual dan menjelaskan bahaya dua primary.
