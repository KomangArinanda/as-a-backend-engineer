# Debrief

## Jelaskan balik
1. Ceritakan ke temanmu: apa bedanya aplikasi dan library di Maven, dan kenapa jar library
   tidak boleh dibungkus plugin Spring Boot.
2. Apa yang terjadi saat `install`, dan siapa saja yang bisa memakai hasilnya?
3. Kapan kamu memakai SNAPSHOT, kapan release, dan bagaimana kamu memilih nomor versi berikutnya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Pipeline CI baru untuk `catalog-service` gagal dengan
  `Could not find artifact id.lab:greeting-lib`. Server CI lama, yang baru dimatikan, selalu
  berhasil. Tidak ada kode yang berubah. Apa penyebabnya, dan apa dua cara menyelesaikannya
  dari sisi Maven?
- **Kriteria tuntas:** Library hanya ada di repository lokal mesin yang pernah menjalankan `install`,
  dan server lama menyimpannya. Solusi: (1) terbitkan library ke repository bersama (modul
  1-03), atau (2) pipeline meng-`install` library dari sumbernya sebelum membangun service.
  Nilai tambah: opsi 1 lebih tahan lama untuk tim.
