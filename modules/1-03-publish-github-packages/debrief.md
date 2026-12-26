# Debrief

## Jelaskan balik
1. Ceritakan: apa beda `install` dan `deploy`, dan apa saja yang dibutuhkan `deploy`?
2. Kenapa token tidak ditulis di `pom.xml`, dan bagaimana `settings.xml` memakainya?
3. Kenapa versi release tidak boleh ditimpa, dan apa yang kamu lakukan kalau ada bug?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Tim memindahkan library internal ke repository manager perusahaan (misalnya Nexus
  atau Artifactory). Build di laptopmu gagal dengan "401 Unauthorized" saat mengunduh dependency
  internal, sementara kolegamu baik-baik saja. Apa yang kamu periksa, urut dari yang paling mungkin?
- **Kriteria tuntas:** `401` berarti identitas tidak diterima: cek `id` repository di pom sama
  dengan `<server>` di `settings.xml`, token atau password kedaluwarsa, atau variabel
  environment kosong. Izin akun yang kurang biasanya muncul sebagai `403`, bukan `401`.
  Nilai tambah: konsepnya sama dengan GitHub Packages, dan token yang bocor harus dicabut.
