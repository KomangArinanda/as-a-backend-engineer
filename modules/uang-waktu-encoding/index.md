---
id: uang-waktu-encoding
title: "Uang, Waktu, dan Encoding"
summary: Menghitung uang dengan BigDecimal dan aturan pembulatan, menyimpan waktu sebagai UTC lalu menampilkannya dalam WIB, WITA, dan WIT, serta membaca dan menulis teks dengan UTF-8.
track: 2
level: core
env: any
est_time: 240m
prereqs: [2-01, 2-02]
status: draft
---

# Uang, Waktu, dan Encoding

Folder modul: `modules/uang-waktu-encoding/`. Setiap berkas maksimal 200 baris. Versi Java mengikuti tabel
"Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Cukup terminal dan JDK. Tidak perlu Maven, Docker, atau database.
Folder kerja mentee: `~/labs/uang-waktu-encoding`.

**Bahasa:** sapa mentee dengan "Anda", istilah teknis dalam bahasa Inggris. Jelaskan dulu, baru bertanya.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-uang-dan-bigdecimal.md`, `k2-waktu-dan-zona.md`, `k3-encoding-utf8.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh`, isi `break-it.md`, atau akar masalah sebelum
mentee mendiagnosis. Ganti `<path-repo>` dengan path lengkap repo, apit dengan tanda kutip bila mengandung
spasi. Modul 2-01 sudah mengenalkan `BigDecimal` dan 2-02 sudah mengenalkan `java.time`: percepat bagian yang
masih diingat mentee, setelah dibuktikan dengan satu contoh ringan.

## Masalah

Toko Anda punya cabang di beberapa kota. Kasirnya mencatat harga, jam transaksi, dan nama barang. Programnya
berjalan tanpa error, tetapi orang keuangan bertanya mengapa angka di laporan tidak sama dengan hitungan
mereka, dan nama barang tertentu tampil aneh di komputer lain. Tiga jenis data ini tampak sederhana, padahal
masing-masing punya aturan yang harus Anda tetapkan sendiri.

**Pertanyaan pemantik:** bila tiga teman membagi tagihan Rp100.000, berapa yang Anda minta dari tiap orang?
(Tidak ada jawaban salah.)

## Gambaran besar

```text
 data masuk ──► ubah ke bentuk yang tepat ──► hitung dan simpan ──► tampilkan
 uang            BigDecimal dari teks          aturan pembulatan      rupiah
 waktu           jam dinding + zona            Instant (UTC)          jam zona pembaca
 teks            byte + charset                String                 byte UTF-8
```

Polanya sama untuk ketiganya: ubah data di pintu masuk dengan informasi lengkap (satuan, zona, charset),
olah dalam bentuk yang tidak ambigu, dan ubah ke bentuk tampilan hanya di pintu keluar.

## Catatan mentor
TODO(mentor): cerita nyata selisih uang, tanggal, atau teks rusak, dan cara Anda menemukannya.

## Rujukan
- Javadoc `java.math.BigDecimal`, paket `java.time`, dan `java.nio.charset`: https://docs.oracle.com/en/java/javase/
- Zona waktu IANA: https://www.iana.org/time-zones
- Unicode: https://www.unicode.org/
