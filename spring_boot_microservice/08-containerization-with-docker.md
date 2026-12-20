# 08 --- Containerization with Docker

**Prioritas:** Wajib

## Tujuan

Peserta mampu mengemas Spring Boot dan dependency-nya sehingga dapat
dijalankan secara konsisten di laptop maupun VPS.

## Teori

  Materi                   Hal yang harus dipahami
  ------------------------ -------------------------------------------
  Container Fundamentals   Image, container, registry
  Dockerfile               Build context, layers, multi-stage build
  Java Container           JVM memory dan container limits
  Docker Compose           Service, network, volume
  Networking               Service discovery melalui Compose network
  Persistence              Volume untuk database
  Configuration            Environment variables dan env file
  Healthcheck              Container health
  Logging                  stdout/stderr dan log collection
  Image Management         Tagging, pull, rebuild

## Praktik

1.  Buat Dockerfile multi-stage untuk aplikasi Spring Boot.
2.  Build dan jalankan image.
3.  Buat Docker Compose berisi aplikasi, PostgreSQL, MongoDB, dan Redis.
4.  Gunakan named volume untuk data database.
5.  Gunakan environment variable untuk konfigurasi.
6.  Pastikan service saling berkomunikasi melalui nama service pada
    Compose network.
7.  Tambahkan healthcheck dan dependency readiness yang sesuai.
8.  Uji restart container dan pastikan data database tetap ada.

## Kompetensi akhir

Peserta mampu membangun image aplikasi, menjalankan stack dengan
Compose, memahami network dan volume, serta memisahkan konfigurasi dari
image.

## Pertanyaan evaluasi

1.  Apa perbedaan image dan container?
2.  Mengapa database memerlukan persistent volume?
3.  Mengapa `localhost` dari dalam container bukan host atau container
    lain?
4.  Apa manfaat multi-stage build?
5.  Mengapa tag image `latest` saja kurang ideal untuk deployment yang
    dapat diulang?
6.  Apa perbedaan container running dan application ready?
