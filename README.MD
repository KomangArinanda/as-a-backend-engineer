# As a Backend Engineer

Silabus praktis backend untuk **mahasiswa Computer Science semester awal**
(misalnya semester 2, baru lulus SMA). Belum perlu pengalaman backend. Dirancang
untuk **6 sampai 9 bulan**, dipandu **AI agent** yang menjelaskan dari nol.
Rencana per bulan ada di [`timeline.md`](timeline.md).

## Prasyarat

- VPS baru dan kosong untuk modul yang membutuhkannya (ditandai `[butuh VPS]`).
  Minimal **1 CPU / 2 GB RAM**, disarankan **2 CPU / 4 GB RAM**. **Tidak perlu di awal:**
  banyak modul bisa dikerjakan di laptop, dan VPS bisa diatur kapan saja lewat menu Pengaturan.
- Akses SSH ke VPS, dan komputer sendiri dengan terminal.
- Satu AI agent yang bisa membaca repo ini (Claude Code atau Codex). Claude Code membaca `CLAUDE.md` (yang mengimpor `AGENTS.md`), Codex membaca `AGENTS.md`.

## Cara memakai

Untuk membaca semua materi dari satu tempat, buka **`index.html`** di browser. Urutannya
mengikuti [`jalur.md`](jalur.md). Menu di bagian atas memuat halaman asli dari `modules/`; tiap halaman tetap bisa dibuka sendiri.

1. Clone repo ini. Jalankan **`./belajar`**: ia membuka agen (Claude Code atau Codex yang
   terpasang) dengan pesan pertama otomatis, jadi mentor langsung menyapa. Pakai `AGENT=codex ./belajar`
   untuk memilih agen. Tanpa peluncur, buka agen di folder ini lalu kirim "halo". Windows: gunakan WSL2.
2. Mentee baru melihat pesan selamat datang dan daftar kemampuan. Mentee baru memilih setup **Cepat** (nama dan minat, langsung belajar) atau **Lengkap** (plus VPS dan mode), lalu diberi menu: mulai urut,
   pilih sendiri dari peta materi, atau ceritakan minat. Mentee lama langsung melihat
   menu lanjut, uji ulang, pilih modul, mock interview, review kerja, cek VPS, atau lihat progres.
   Progres tersimpan di `progress.md` (lokal). Salin berkas itu untuk pindah komputer.
3. Belajar satu modul per beberapa sesi (alur 8 langkah di `AGENTS.md`). Modul tuntas bila semua poin **[W]** tuntas di review hasil.

Jenis sesi: **Sesi baru · Ulang · Break-it · Mock interview · Review kerja** (detail di `AGENTS.md`).

## Level poin materi

**[W]** Wajib · **[S]** Seharusnya tahu · **[B]** Bonus

## Peta track

Benang merah: satu service nyata tumbuh di VPS sepanjang program.

| Track | Fokus |
|---|---|
| 0 Dasar | Terminal, Java pertama, Git, jaringan dan HTTP, Linux dan SSH |
| 1 Build tool | Maven, library sendiri, publish ke repository |
| 2 Java | Dasar, modern, JVM dan memori, konkurensi, design pattern |
| 3 Database | PostgreSQL di Compose, data modeling, index, EXPLAIN, SQL lanjutan, transaksi |
| 4 Spring Boot: Fondasi | Spring Core, konfigurasi, JPA, Flyway, layering, validasi, transaksi |
| 5 Testing | Unit test per layer, integration test, automation API |
| 6 Spring Boot: Layanan Siap Produksi | Upload aman, async, JWT, observability |
| 7 Kafka | Event-driven, partisi, delivery semantics, idempotency, DLQ |

Track berikutnya (Docker dan Compose lanjut, VPS, reverse proxy, TLS, CI/CD, operasi,
code review) nomornya menyusul. Rencana Track 3 sampai 7 ada di `maintainer/roadmap-track-3-6.md`, Track 8 sampai 10 di `maintainer/roadmap-track-8-10.md`.

Daftar modul akan mengisi folder `modules/` (satu file per modul, format di `templates/module.md`).

## Versi referensi

Satu-satunya tempat versi ditulis. Modul tidak boleh menyebut versi sendiri.

| Komponen | Versi |
|---|---|
| OS VPS | TODO(verify): Ubuntu LTS terbaru |
| Java | 21 |
| Spring Boot | 4.2.1 |
| PostgreSQL | 18 |
| Redis | TODO(verify) |
| MongoDB | TODO(verify) |
| Nginx | TODO(verify) |
| Apache Kafka (image `apache/kafka`, mode KRaft) | 4.4.0 |
| Kafka UI (image `ghcr.io/kafbat/kafka-ui`) | v1.5.1 |
| Spring for Apache Kafka | 4.2.1 (ikut BOM Spring Boot 4.2.1, terukur di modul 7-04) |
| Docker Engine + Compose plugin | 29.3.0 dan Compose 5.1.0 (versi yang dipakai menguji lab) |

## Struktur repo

```
AGENTS.md           pintu masuk agen mentor (Codex membaca ini)
CLAUDE.md           pointer ke AGENTS.md (Claude Code membaca ini)
README.MD           pintu masuk manusia, peta track, versi referensi
belajar             peluncur: buka agen dengan pesan pertama otomatis
protocol/           aturan mentor, dipecah per kapan dibaca (index.md)
skills/             skill mentee (sumber tunggal)
.claude/skills/     symlink ke skills/ untuk Claude Code
.agents/skills/     symlink ke skills/ untuk Codex
templates/          progress.md
index.html          navigasi semua materi (dibuat otomatis)
jalur.md            urutan belajar (fase, wajib, pilihan)
modules/            modul, satu folder per modul (diisi bertahap)
progress.md         milik mentee, tidak di-commit
maintainer/         area penulis repo, BUKAN untuk mentee
```

Aturan dokumen: satu `.md` maksimal 200 baris. Isi yang panjang dipecah menjadi
package (`index.md` + berkas pecahan).

## Skill (mentee)

`start` · `setup` · `doctor` · `preflight` · `vps-check` · `lab-verify` · `break-it`. Detail di `AGENTS.md`.

## Bekerja mandiri

Repo ini dirancang untuk dipakai mentee sendirian bersama agen mereka. Tidak ada
manusia yang membaca progres Anda. Jika agen menemukan modul yang cacat, ia
mencatatnya di bagian "Catatan untuk maintainer" di `progress.md`. Anda boleh
mengirimnya sebagai issue, tetapi itu pilihan.

## Untuk maintainer

Buka agen dengan folder kerja `maintainer/` dan baca `maintainer/AGENTS.md`.
Menulis modul, linting, dan draf lama ada di sana.
