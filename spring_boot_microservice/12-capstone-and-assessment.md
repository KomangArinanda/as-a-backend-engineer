# 12 --- Capstone & Assessment

## Tujuan capstone

Setiap peserta membangun satu backend service menggunakan Spring Boot
dari project kosong hingga dapat diakses melalui domain HTTPS di VPS.

## Arsitektur target

``` text
Client
  |
  | HTTPS :443
  v
Domain / DNS
  |
  v
VPS Public IP
  |
  v
Nginx (reverse proxy + TLS)
  |
  | internal network
  v
Spring Boot API container
  |          |          |
  v          v          v
PostgreSQL  MongoDB    Redis
  (volume)   (volume)   (sesuai kebutuhan)
```

Diagram ini merupakan target latihan satu VPS, bukan rekomendasi
arsitektur high availability untuk production berskala besar.

## Rencana 12 minggu

  -----------------------------------------------------------------------
  Minggu                  Fokus                   Output
  ----------------------- ----------------------- -----------------------
  01                      Project foundation      Project Spring Boot
                                                  berjalan

  02                      REST API design         CRUD API, DTO,
                                                  validation, error
                                                  handling

  03                      PostgreSQL              Schema, JPA, migration,
                                                  transaction

  04                      MongoDB                 Document model dan
                                                  query

  05                      Redis                   Cache dengan TTL dan
                                                  invalidation

  06                      Security &              Endpoint terlindungi
                          configuration           dan profile terpisah

  07                      Testing                 Unit dan integration
                                                  test

  08                      Docker                  Dockerfile dan Compose
                                                  stack

  09                      VPS preparation         VPS aman dan Docker
                                                  terpasang

  10                      Domain, Nginx, HTTPS    Service dapat diakses
                                                  melalui domain

  11                      Production release      Deployment, logs,
                                                  backup, rollback

  12                      Capstone review         Demo, troubleshooting,
                                                  evaluasi
  -----------------------------------------------------------------------

## Syarat fungsional minimum

-   Minimal satu resource bisnis dengan CRUD.
-   Minimal satu alur bisnis yang melibatkan validasi dan aturan bisnis.
-   PostgreSQL sebagai penyimpanan utama untuk data
    relasional/transaksional.
-   MongoDB untuk satu use case dokumen yang masuk akal.
-   Redis untuk satu use case cache atau data sementara.
-   API memiliki error response konsisten.
-   Endpoint sensitif dilindungi authentication/authorization.
-   Unit test dan integration test tersedia.

## Syarat deployment minimum

-   Aplikasi berjalan dalam Docker container.
-   Dependency berjalan melalui Docker Compose atau service yang
    dikelola secara eksplisit.
-   Data database menggunakan persistent volume.
-   Konfigurasi production dipisahkan dari source code.
-   VPS menggunakan user non-root untuk aktivitas deployment.
-   Firewall hanya membuka port yang diperlukan.
-   Domain diarahkan ke VPS.
-   Nginx meneruskan request ke aplikasi.
-   HTTPS aktif.
-   Health endpoint dan log dapat diperiksa.
-   Peserta mampu melakukan update dan rollback dasar.

## Demo akhir

Peserta harus mampu:

1.  Menjelaskan arsitektur dan alasan pemilihan PostgreSQL, MongoDB, dan
    Redis.
2.  Menunjukkan satu request dari domain hingga Spring Boot.
3.  Menjelaskan konfigurasi Docker Compose dan network.
4.  Menunjukkan migration dan data persistence setelah container
    restart.
5.  Menunjukkan test yang dijalankan.
6.  Memeriksa log dan health service.
7.  Menangani satu skenario gangguan yang diberikan mentor.
8.  Menjelaskan langkah deployment versi baru dan rollback.

## Rubrik penilaian

  Area                                      Bobot
  ------------------------------------ ----------
  Spring Boot structure & API design          15%
  PostgreSQL & transaction                    15%
  MongoDB & Redis usage                       15%
  Security & configuration                    10%
  Testing                                     10%
  Docker & Compose                            10%
  VPS, DNS, Nginx & HTTPS                     15%
  Troubleshooting & explanation               10%
  **Total**                              **100%**

## Catatan mentor

-   Jangan menilai peserta hanya dari aplikasi yang berhasil berjalan.
-   Minta peserta menjelaskan alasan memilih setiap komponen.
-   Berikan skenario kegagalan: database tidak tersedia, Redis mati,
    domain salah konfigurasi, certificate bermasalah, disk hampir penuh.
-   Pastikan peserta memahami batasan single VPS: satu host tetap
    menjadi single point of failure.
-   Hindari menambahkan Kubernetes atau banyak microservice sebelum
    peserta menguasai satu service yang dapat dioperasikan dengan baik.
-   Nilai kemampuan memahami, mengimplementasikan, mengoperasikan, dan
    men-troubleshoot sistem.
