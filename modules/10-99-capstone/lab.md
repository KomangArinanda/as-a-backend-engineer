# Tugas mandiri: rancang dan buktikan sistem KRS

Gerbang 4. Anda mengerjakan sendiri. Folder kerja: `~/labs/track10/10-99` (Persiapan ada di `index.md`).
Baca `KEBUTUHAN.md` sampai selesai lebih dulu. Tulisan Anda masuk ke `RANCANGAN.md` dan `ADR.md`.
Kerjakan berurutan. Tiap tahap punya hasil yang bisa dilihat.

## Tahap 1: kebutuhan (30 menit)
Isi bagian `## 1` di `RANCANGAN.md`. Pisahkan **fungsi** (apa yang dilakukan pengguna) dari **mutu** (seberapa
cepat, benar, dan tahan). Tulis juga yang sengaja tidak dikerjakan dan pertanyaan Anda.
**Hasil:** minimal 3 fungsi, 3 mutu berangka, 2 di luar lingkup, 2 pertanyaan.

## Tahap 2: estimasi (30 menit)
Ganti lima angka `0` di `Estimasi.java` dengan hitungan dari tabel `KEBUTUHAN.md`, lalu jalankan:

    java Estimasi.java

Salin keluarannya ke bagian `## 2` dan tulis arti tiap angka dalam satu kalimat.
**Hasil:** lima angka bukan nol, masing-masing dengan arti.

## Tahap 3: rancangan (45 menit)
Di bagian `## 3` gambar kotak dan panah dari mahasiswa sampai data tersimpan, lalu tuliskan jalur satu request
"ambil kelas". Di bagian `## 4` isi tabel penyimpanan: data apa, di mana, mengapa, apa alternatif yang ditolak.
**Hasil:** satu diagram, satu jalur, minimal 3 baris tabel.

## Tahap 4: mode kegagalan (30 menit)
**Mode kegagalan** adalah satu cara sesuatu bisa rusak. Di bagian `## 5` isi minimal 4 baris. Pikirkan tiap
kotak di diagram Anda: apa yang terjadi bila ia mati, lambat, penuh, atau menerima permintaan yang sama dua kali.
**Hasil:** tiap baris punya cara mengetahui dan tindakan.

## Tahap 5: ADR (30 menit)
Isi `ADR.md` untuk satu keputusan terpenting: bagaimana sistem menjaga janji J1 sampai J3. Jawab juga usulan
teman Anda: "Pakai microservices dan antrean pesan sejak awal."
**Hasil:** kelima bagian terisi, ada alternatif yang ditolak dengan alasan.

## Tahap 6: bangun irisan (75 menit)
Irisannya adalah `POST /api/krs?kelas={id}` dengan header `X-Mahasiswa`. Sebagian besar sudah jadi. Anda hanya
mengisi method `ambil` di `src/main/java/lab/idp/krs/PendaftaranService.java`. Bila perlu index atau
constraint, tulis di `sql/tambahan.sql`.

Tabel yang tersedia: `kelas(id, nama, kuota, terisi)` dan `pendaftaran(id, mahasiswa, kelas_id, dibuat)`.
Lihat `sql/skema.sql`. Sesudah mengubah kode, jalankan `nyala`, lalu:

    curl -s -X POST -H 'X-Mahasiswa: sari' 'localhost:59090/api/krs?kelas=1'
    bash $A/uji.sh | tee sesudah.txt

Sebelum diisi, jawabannya `{"hasil":"belum-dibuat"}`. Jalankan `uji.sh` sekali pada keadaan itu dan simpan
sebagai `sebelum.txt`. Pemeriksa hanya memberi tahu **janji mana** yang belum dipenuhi, bukan sebabnya. Ia
membuat kelas uji baru tiap kali dijalankan.

Bila `skema` gagal membuat constraint karena data latihan sudah kotor, kosongkan dengan `ulangdata`.
**Hasil:** `J1` sampai `J6` lulus.

## Tahap 7: uji beban dan tinjau ulang (60 menit)
Jalankan:

    ulangdata
    nyala
    beban 600 40 101 20
    beban 600 40 121 20

Artinya: 600 request, 40 bersamaan, tersebar ke 20 kelas mulai nomor 101, lalu mulai nomor 121. Tiap kelas 40
kursi. Di bagian `## 6` catat kedua keluaran (`throughput` dalam request per detik, `p95` dalam milidetik), lalu
jawab:
- Mengapa percobaan pertama dan kedua bisa berbeda, dan mana yang Anda laporkan?
- Bandingkan dengan angka puncak dari tahap 2. Apa yang boleh dan tidak boleh disimpulkan dari mesin lab ini?
- Bagian mana yang Anda duga menjadi batas pertama, dan bukti apa yang Anda perlukan untuk memastikannya?

Perbarui `ADR.md` bila hasil ukur mengubah pendapat Anda.
**Hasil:** dua keluaran, perbandingan, dan batas kesimpulan.

## Keadaan akhir
`nyala` berhasil, `sesudah.txt` menunjukkan janji lulus, dua berkas tulisan lengkap.

## Petunjuk
Mintalah kepada mentor. Mentor menjawab bertahap; jangan membuka `petunjuk-mentor.md`.
