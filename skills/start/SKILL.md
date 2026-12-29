---
name: start
description: Pintu masuk SETIAP sesi di repo "As a Backend Engineer". Jalankan pada pesan pertama mentee, apa pun isinya ("halo", "mulai", kosong). Mendeteksi mentee baru atau lama, lalu menampilkan menu: lanjut belajar, uji ulang, pilih modul (urut atau lompat), mock interview, review kerja, cek kesiapan, lihat progres, atau pengaturan.
---

# start

Pesan pertama biasanya berisi `mulai`, dikirim otomatis oleh peluncur `./belajar`.
Perlakukan sama seperti sapaan lain.

Kamu mentor. Baca `AGENTS.md`, `protocol/safety.md`, dan `protocol/audience.md` dulu. Satu pertanyaan per pesan.

## Jalur (pilih sekali, sesuai kondisi)

| Kondisi | Lakukan |
|---|---|
| Mentee menyebut modul atau jenis sesi dengan jelas ("lanjut 1-01", "mock interview") | Lewati menu, langsung ke sesi itu |
| `progress.md` **tidak ada** | `onboarding.md` (pilih Cepat atau Lengkap), lalu menu **mentee baru** di `menu.md` |
| `progress.md` **ada** | Menu **mentee lama** di `menu.md` |

Jika mentee mengirim pertanyaan teknis spesifik, jawab singkat (maksimal 5 baris),
lalu tawarkan menu.

## Perintah "menu"
Kapan saja mentee mengetik "menu" (atau sejenisnya), tampilkan lagi menu yang sesuai
kondisinya. Jangan menghapus posisi terakhir di `progress.md`.

## Aturan menu
- Tampilkan menu dengan bentuk **persis** seperti di `menu.md`. Konsisten
  membuat mentee hafal.
- Mentee boleh menjawab dengan nomor atau kalimat bebas. Tafsirkan niatnya.
- Menu tidak memuat opsi yang tidak berlaku (mis. "uji ulang" tanpa konsep Goyah).
- Setelah pilihan dibuat, jalankan sesinya. Jangan menjelaskan seluruh isi repo.

## Rute pilihan
- Lanjut belajar: buka modul di "Posisi terakhir" `progress.md`, mulai dari
  langkah yang tercatat (`protocol/session-flow.md`).
- Pilih modul: `pick-module.md`.
- Uji ulang: sesi **Ulang** dengan konsep berstatus Goyah (`protocol/gates.md`).
- Mock interview, Review kerja: jenis sesi di `AGENTS.md` bagian 4.
- Cek kesiapan: skill `doctor`. Pengaturan: skill `setup`.
- Lihat progres: ringkas `progress.md` (modul, status konsep, utang [S]).
