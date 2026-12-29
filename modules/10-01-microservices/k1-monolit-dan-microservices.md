# K1. Monolit modular dan microservices [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Satu aplikasi dikerjakan makin banyak orang. Setiap perubahan kecil berarti seluruh aplikasi
  dibangun dan dinyalakan ulang.
- **Inti:** Monolit adalah satu aplikasi yang dijalankan sebagai satu program. Microservices adalah beberapa
  aplikasi kecil yang dijalankan terpisah dan berbicara lewat jaringan.
- **Istilah:** *monolit* (satu program), *modul* (bagian di dalam satu program), *monolit modular* (monolit yang
  modulnya berbatas jelas), *deploy* (memasang versi baru supaya dipakai pengguna), *API* (daftar permintaan yang
  boleh diajukan ke sebuah bagian).
- **Analogi:** Satu warung dengan beberapa meja kerja, dibandingkan beberapa warung terpisah. Analogi berhenti di
  sini: antar warung orang bisa berteriak, sedangkan antar service setiap pesan bisa hilang atau terlambat.
- **Mekanisme:**
  1. Di monolit, modul saling memanggil sebagai pemanggilan method: sangat cepat, dan tidak putus di tengah jalan.
  2. Modul yang rapi hanya dipakai lewat satu pintu (di lab: `KatalogApi`).
  3. Di microservices, panggilan yang sama menjadi request HTTP: lebih lambat, bisa gagal, bisa menggantung.
  4. Imbalannya: tiap service bisa di-deploy, diperbanyak, dan dipegang tim sendiri.
- **Contoh:** 100 nama produk diminta satu per satu lewat jaringan yang tiap jawabannya tertunda 20 ms memakan
  sekitar 2 detik; diminta sekaligus, sekitar 0,02 detik.
- **Salah kaprah:** "Microservices selalu lebih baik." Tidak; ada biaya jaringan, pemantauan, dan data.
  "Monolit pasti berantakan." Tidak; kerapian datang dari batas modul.
- **Rangkuman:** mulai dari monolit modular; pisahkan bila ada alasan nyata; panggilan jaringan bukan panggilan
  method.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi perpustakaan kecil dikerjakan 2 orang. Teman Anda mengusulkan 6 microservices "supaya
  profesional". Apa saran Anda, dan kejadian apa yang membuat Anda berubah pikiran nanti?
- **Pertanyaan varian:** Modul cetak sertifikat menghabiskan CPU sehingga halaman lain ikut lambat, sedangkan
  modul lain jarang berubah. Apakah semua modul perlu dipecah? Jelaskan.
- **Kriteria tuntas:** memilih monolit modular dengan menyebut minimal satu biaya pemecahan, dan menyebut pemicu
  yang nyata (tim berebut deploy, satu bagian perlu diperbanyak sendiri, atau kegagalan perlu dipisah). Varian:
  cukup memisahkan modul sertifikat.
- **Jawaban keliru yang lazim:** "Microservices membuat aplikasi otomatis lebih cepat."

## Hands-on
- **Persiapan penjelasan:** `grep` mencari teks di berkas. `-r` berarti seluruh folder, `-l` hanya mencetak nama
  berkas. Kita memeriksa lewat pintu mana modul pesanan menyentuh katalog.
- **Prediksi (pertanyaan ke mentee):** Di berapa berkas perintah SQL untuk tabel `produk` berada?
- **Perintah:**
  ```
  grep -rh "^import lab.idp.toko" $T/pesanan | sort | uniq -c
  grep -rlE "FROM produk|UPDATE produk" $T
  ```
- **Hasil diharapkan:** baris import `KatalogApi` (2), `KatalogException` (1), `Produk` (1), lalu hanya
  `.../katalog/KatalogLokal.java`.
- **Gerbang 2:** Modul pesanan tidak menyentuh tabel `produk` sendiri, sehingga isi pintu `KatalogApi` bisa
  diganti tanpa mengubah modul pesanan.
