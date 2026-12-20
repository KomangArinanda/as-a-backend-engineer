# 07 --- Testing & Code Quality

**Prioritas:** Wajib

## Tujuan

Peserta mampu membuktikan behavior aplikasi melalui test dan menjaga
kualitas perubahan sebelum deployment.

## Teori

  Materi                Hal yang harus dipahami
  --------------------- ---------------------------------------
  JUnit 5               Test lifecycle dan assertions
  Mockito               Mock, stub, verify
  Unit Testing          Menguji unit secara terisolasi
  Spring Test           Application context dan test slices
  MockMvc               Menguji MVC endpoint
  Integration Testing   Database dan dependency nyata
  Testcontainers        Dependency dalam container untuk test
  Test Data             Fixture dan cleanup
  Build Pipeline        Compile, test, package
  Code Quality          Static analysis dan formatting

## Praktik

1.  Tulis unit test untuk business service.
2.  Tulis controller test untuk status dan response API.
3.  Buat integration test untuk repository.
4.  Gunakan Testcontainers jika sesuai agar test database lebih
    representatif.
5.  Uji validasi dan error handling.
6.  Jalankan seluruh test melalui Maven/Gradle.
7.  Pastikan build gagal jika test gagal.

## Kompetensi akhir

Peserta mampu memilih jenis test yang tepat, membuat test yang
repeatable, dan menjalankan test sebagai bagian dari proses build.

## Pertanyaan evaluasi

1.  Apa perbedaan unit test dan integration test?
2.  Kapan mock membantu dan kapan justru menyembunyikan masalah?
3.  Mengapa test tidak boleh bergantung pada urutan eksekusi?
4.  Apa manfaat Testcontainers?
5.  Apa yang harus dibuktikan oleh test pada sebuah business use case?
