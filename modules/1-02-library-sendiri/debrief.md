# Debrief

## Jelaskan balik
1. Ceritakan ke temanmu: apa bedanya aplikasi dan library di Maven, dan kenapa jar library
   tidak boleh dibungkus plugin Spring Boot.
2. Apa yang terjadi saat `install`, dan siapa saja yang bisa memakai hasilnya?
3. Kapan kamu memakai SNAPSHOT, kapan release, dan bagaimana kamu memilih nomor versi berikutnya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Rekan satu tim meng-clone `catalog-service` dan menjalankan build. Gagal dengan
  pesan bahwa `id.lab:greeting-lib` tidak ditemukan. Di laptopmu build-nya berhasil. Apa
  penyebabnya, dan apa dua cara menyelesaikannya dari sisi Maven?
- **Kriteria tuntas:** Library hanya ada di repository lokal laptop pemilik (`install` tidak
  membagikan ke siapa pun). Solusi: (1) terbitkan library ke repository bersama yang bisa
  diakses semua (bahan modul 1-03), atau (2) rekan meng-`install` library dari sumbernya di
  komputernya sendiri. Nilai tambah: menyebut bahwa opsi 1 lebih tahan lama untuk tim.
