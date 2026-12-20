# 07 --- DevOps & Infrastructure Fundamentals

**Prioritas:** Wajib

## Tujuan

Peserta memahami bagaimana aplikasi dikemas, dikonfigurasi, dirilis, dan
dijalankan di environment production.

## Materi

  Materi               Hal yang harus dipahami
  -------------------- -----------------------------------
  Linux Server         SSH, users, permissions
  Docker               Image, container, volume, network
  CI/CD                Build, test, deploy
  Environment          Development, staging, production
  Reverse Proxy        Nginx, ingress
  Cloud Fundamentals   VM, networking, storage
  Deployment           Rolling deployment, rollback
  Configuration        Environment configuration
  Infrastructure       DNS, firewall, ports

## Kompetensi akhir

Peserta mampu melakukan deployment aplikasi sederhana ke Linux VM,
memahami konfigurasi runtime, dan mengikuti alur build-test-deploy.

## Praktik yang disarankan

-   Buat Dockerfile untuk aplikasi backend.
-   Jalankan aplikasi dan database menggunakan Docker Compose.
-   Deploy aplikasi ke VM Linux latihan.
-   Konfigurasikan environment variable tanpa menyimpan secret di
    repository.
-   Pasang reverse proxy dan akses aplikasi melalui domain.
-   Lakukan rollback ke versi aplikasi sebelumnya.

## Pertanyaan evaluasi

1.  Apa perbedaan image dan container?
2.  Mengapa konfigurasi environment perlu dipisahkan?
3.  Apa fungsi reverse proxy?
4.  Apa yang sebaiknya dilakukan jika deployment gagal?
5.  Apa perbedaan development, staging, dan production?
6.  Mengapa aplikasi perlu graceful shutdown saat deployment?
