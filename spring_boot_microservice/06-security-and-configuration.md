# 06 --- Security & Configuration

**Prioritas:** Wajib

## Tujuan

Peserta mampu mengamankan endpoint dan mengelola konfigurasi aplikasi
dengan benar untuk beberapa environment.

## Teori

  Materi              Hal yang harus dipahami
  ------------------- ---------------------------------------
  Spring Security     Security filter chain, authentication
  Authentication      Session, token, JWT concepts
  Authorization       Role, authority, method security
  Password            Password hashing dan encoder
  CORS                Browser cross-origin policy
  CSRF                Kapan relevan dan mitigasinya
  Secrets             Password database, token, API key
  Profiles            Local, test, production
  Configuration       Externalized configuration
  Actuator Security   Melindungi management endpoints

## Praktik

1.  Konfigurasikan Spring Security.
2.  Amankan endpoint berdasarkan role/authority.
3.  Implementasikan authentication sederhana sesuai kebutuhan project.
4.  Simpan password menggunakan password encoder yang sesuai.
5.  Pisahkan konfigurasi local dan production.
6.  Pastikan secret tidak masuk ke Git atau Docker image.
7.  Batasi akses ke Actuator dan endpoint internal.
8.  Uji akses unauthenticated, forbidden, dan authorized.

## Kompetensi akhir

Peserta mampu mengamankan API dasar, membedakan authentication dan
authorization, serta memasok konfigurasi production tanpa membocorkan
secret.

## Pertanyaan evaluasi

1.  Apa peran SecurityFilterChain?
2.  Apa perbedaan 401 dan 403?
3.  Apa perbedaan role dan authority?
4.  Mengapa JWT tidak otomatis berarti API aman?
5.  Mengapa secret tidak boleh di-hardcode?
6.  Endpoint Actuator mana yang boleh diekspos ke publik?
