# K5. CDN dan shared cache [B]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Semua mahasiswa dari berbagai kota mengambil fotokopi modul yang sama ke satu toko di kota pusat.
- **Inti:** Salinan disimpan di tempat yang dekat dengan pengguna. Jaringan tempat penyimpanan seperti itu disebut CDN.
- **Istilah baru:** cache, CDN, origin; edge, TTL, cache key.
- **Mekanisme:** Edge mengenali permintaan dari alamatnya (cache key). Belum ada salinan: `MISS`, ambil ke origin lalu simpan. Ada dan masih segar: `HIT`. Sudah lewat TTL: `EXPIRED`, ambil lagi. Origin gagal dan salinan lama diizinkan: `STALE`. Data pribadi tidak boleh disimpan bersama, karena orang lain bisa menerimanya.
- **Analogi:** Fotokopian cabang dekat kampus. Analogi berhenti di sini: berkas asli bisa berubah tanpa cabang tahu.
- **Salah kaprah umum:** (1) "CDN mempercepat semua request." Data pribadi tetap ke origin. (2) "Begitu berkas diganti, semua orang langsung melihat yang baru." Salinan lama bertahan sampai TTL habis atau dibuang.
- **Pendalaman:** [S] Purge, anycast. [B] Edge compute.

## Cek pemahaman (gerbang 1)
Ajukan sesudah penjelasan. Jangan bacakan kriteria tuntas.
- **Pertanyaan:** Edge menyimpan `/statis/menu.css` pukul 10.00 dengan TTL 10 menit. Berkas di origin diubah pukul 10.02. Versi mana yang diterima pengunjung pukul 10.05 dan pukul 10.15? Sebutkan juga status cache-nya.
- **Pertanyaan varian:** Bagaimana pukul 10.15 bila origin mati sejak 10.12 dan salinan lama diizinkan?
- **Kriteria tuntas:** 10.05: versi lama, `HIT`. 10.15: TTL habis, `EXPIRED`, versi baru diambil. Varian: versi lama, `STALE`.

## Hands-on
- **Sebelum mulai:** Lab meniru satu edge dengan Nginx yang sama. Fungsi `h` di bawah hanya menampilkan baris status dan `X-Cache`.
- **Prediksi (pertanyaan ke mentee):** Kedua aplikasi dimatikan. Apa yang terjadi pada berkas `app.css` yang sudah pernah diminta, dan pada `/api/produk/1`?
- **Perintah 1, pasang cache.** Cari komentar `BARU di K5`.
  ```
  cd ~/labs/track8/8-02
  cat $A/latihan/k5-toko.conf
  cp $A/latihan/k5-toko.conf nginx/conf.d/toko.conf
  muat
  h() { curl -s -D - -o /dev/null "$@" | tr -d '\r' | grep -iE '^(HTTP|x-cache)' | tr '\n' ' '; echo; }
  ```
- **Perintah 2, minta berkas tiga kali.** Permintaan ketiga memakai alamat yang sedikit berbeda.
  ```
  h $G/statis/app.css
  h $G/statis/app.css
  h "$G/statis/app.css?v=2"
  ```
- **Perintah 3, tunggu TTL (10 detik) habis.**
  ```
  sleep 11; h $G/statis/app.css
  ```
- **Perintah 4, matikan kedua aplikasi.**
  ```
  curl -s -X POST http://127.0.0.1:58820/admin/mati; curl -s -X POST http://127.0.0.1:58821/admin/mati
  sleep 12; h $G/statis/app.css; h $G/api/produk/1
  ```
- **Perintah 5, hidupkan lagi.**
  ```
  docker compose up -d --force-recreate app1 app2 && siap && muat
  ```
- **Hasil diharapkan:** `MISS`, `HIT`, `MISS`, lalu `EXPIRED`. Dengan aplikasi mati: `app.css` `200` `STALE`, sedangkan `/api/produk/1` `502`.
- **Gerbang 2:** Minta mentee menjelaskan arti tiap nilai `X-Cache` yang muncul.
