# 06 --- Security Fundamentals

**Prioritas:** Wajib

## Tujuan

Peserta mampu mengenali risiko keamanan umum dalam aplikasi backend dan
menerapkan praktik dasar yang aman.

## Materi

  Materi               Hal yang harus dipahami
  -------------------- ----------------------------------
  Authentication       Session, JWT, OAuth 2.0
  Authorization        RBAC, permission
  Password Security    Hashing, salt
  Web Security         OWASP Top 10
  SQL Injection        Parameterized queries
  XSS & CSRF           Attack vectors dan mitigasi
  Rate Limiting        Abuse prevention
  Secrets Management   API keys, credentials
  Data Protection      Encryption at rest/in transit
  Secure API           Input validation, access control

## Kompetensi akhir

Peserta mampu membedakan authentication dan authorization, melindungi
credential, memvalidasi input, serta mengenali kerentanan umum pada API.

## Praktik yang disarankan

-   Implementasikan login dengan password hashing yang sesuai.
-   Terapkan authorization pada endpoint berdasarkan role/permission.
-   Uji endpoint terhadap akses tanpa autentikasi dan akses lintas user.
-   Gunakan parameterized query.
-   Pindahkan secret dari source code ke konfigurasi yang aman.
-   Lakukan threat review sederhana pada satu fitur.

## Pertanyaan evaluasi

1.  Apa perbedaan authentication dan authorization?
2.  Mengapa password tidak boleh dienkripsi secara reversible atau
    disimpan plaintext?
3.  Apa risiko IDOR/Broken Access Control?
4.  Apa perbedaan hashing dan encryption?
5.  Mengapa validasi di frontend tidak cukup?
6.  Mengapa secret tidak boleh dimasukkan ke Git?
