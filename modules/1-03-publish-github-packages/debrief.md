# Debrief

## Jelaskan balik
1. Ceritakan: apa beda `install` dan `deploy`, dan apa saja yang dibutuhkan `deploy`?
2. Kenapa token tidak ditulis di `pom.xml`, dan bagaimana `settings.xml` memakainya?
3. Kenapa versi release tidak boleh ditimpa, dan apa yang kamu lakukan kalau ada bug?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Tim memindahkan library internal ke repository manager perusahaan (misalnya Nexus
  atau Artifactory). Build di laptopmu gagal dengan "401 Unauthorized" saat mengunduh dependency
  internal, sementara kolegamu baik-baik saja. Apa yang kamu periksa, urut dari yang paling mungkin?
- **Kriteria tuntas:** Cek `id` repository di pom dan `<server>` di `settings.xml` sama; token atau
  password kadaluarsa atau variabel environment kosong; izin akun ke repository. Nilai tambah:
  menyebut bahwa konsepnya sama dengan GitHub Packages, hanya URL dan produknya berbeda, dan
  bahwa token yang bocor harus dicabut.
