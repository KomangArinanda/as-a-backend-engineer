# 02 --- REST API & Application Design

**Prioritas:** Wajib

## Tujuan

Peserta mampu membangun API yang konsisten, mudah dipahami, dan memiliki
pemisahan tanggung jawab yang jelas.

## Teori

  Materi              Hal yang harus dipahami
  ------------------- ----------------------------------------------
  REST                Resource, HTTP method, status code
  Controller          Request mapping dan HTTP boundary
  DTO                 Request/response model vs persistence entity
  Service Layer       Business rules dan use case
  Repository          Abstraksi akses data
  Mapping             Konversi DTO, domain, entity/document
  Validation          Bean Validation dan custom validation
  Error Handling      `@ControllerAdvice`, error response
  Pagination          Page, size, sorting
  API Documentation   OpenAPI/Swagger
  API Evolution       Backward compatibility dan versioning dasar

## Praktik

1.  Buat CRUD API untuk resource utama capstone.
2.  Pisahkan controller, service, repository, DTO, dan persistence
    model.
3.  Terapkan validasi request.
4.  Buat format error response yang konsisten.
5.  Tambahkan pagination dan sorting.
6.  Dokumentasikan API menggunakan OpenAPI.
7.  Uji API dengan curl atau Postman/Insomnia.

## Kompetensi akhir

Peserta mampu membuat REST API dengan kontrak yang jelas, validasi yang
benar, error handling konsisten, dan struktur aplikasi yang mudah
dikembangkan.

## Pertanyaan evaluasi

1.  Mengapa entity database sebaiknya tidak langsung menjadi response
    API?
2.  Apa tanggung jawab controller dan service?
3.  Kapan menggunakan 400, 401, 403, 404, dan 409?
4.  Mengapa validasi perlu dilakukan di backend?
5.  Apa risiko mengubah response API tanpa mempertimbangkan client yang
    sudah ada?
