# 09 --- VPS Linux & Production Preparation

**Prioritas:** Wajib

## Tujuan

Peserta mampu menyiapkan VPS Linux sebagai host production dengan akses
yang terkontrol dan resource yang dipahami.

## Teori

  Materi                Hal yang harus dipahami
  --------------------- -------------------------------------------
  VPS Fundamentals      vCPU, RAM, disk, bandwidth
  Linux Access          SSH, key-based authentication
  Users & Permissions   Non-root user, sudo
  Firewall              Inbound ports dan allowlist
  Package Management    Update dan security patches
  Time & Logs           Timezone, journald
  Disk & Memory         Resource monitoring
  Docker on VPS         Runtime dan Compose plugin
  Network               Public IP, private network, port exposure
  Operations            Restart policy dan boot behavior

## Praktik

1.  Provision satu VPS Linux.
2.  Buat user deployment non-root dengan hak akses yang diperlukan.
3.  Konfigurasikan SSH key dan amankan akses SSH.
4.  Update package sistem.
5.  Konfigurasikan firewall: buka hanya port yang diperlukan, umumnya
    SSH, HTTP, dan HTTPS.
6.  Instal Docker Engine dan Docker Compose plugin dari sumber resmi.
7.  Periksa CPU, memory, disk, dan penggunaan network.
8.  Pastikan database tidak diekspos langsung ke public internet.
9.  Siapkan direktori deployment dan file konfigurasi dengan permission
    yang sesuai.

## Kompetensi akhir

Peserta mampu menyiapkan VPS, mengaksesnya secara aman, memasang Docker,
mengatur firewall, dan memahami batas resource server.

## Pertanyaan evaluasi

1.  Mengapa aplikasi sebaiknya tidak dijalankan sebagai root?
2.  Port apa yang perlu dibuka untuk web service dengan HTTPS?
3.  Mengapa port database sebaiknya tidak dibuka ke internet publik?
4.  Bagaimana memeriksa apakah disk atau memory hampir habis?
5.  Apa risiko menggunakan password SSH tanpa pembatasan?
