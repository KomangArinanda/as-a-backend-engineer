# Panduan halaman materi untuk pemula

Pembaca: orang yang belum pernah mendengar topiknya. Jangan mengandaikan apa pun.

## Urutan halaman (tetap)
1. **Tujuan** (`.goal`): 3 butir "setelah baca ini, kamu akan tahu".
2. **Cerita** (`.story`): masalah nyata tanpa alat, ringkas, di akhir sebut alatnya.
3. **Istilah baru** (`.terms`): semua istilah baru, **sebelum** dipakai di bawahnya.
4. **Cara kerja** (`.flow`): 3-4 langkah dalam kotak berpanah.
5. **Isi dan contoh nyata**: potongan file, struktur folder, keluaran perintah.
6. **Salah kaprah** (`.box.bad`): 2-3 buah, ambil dari `.md`.
7. **Rangkuman** (`.box.good`, daftar bernomor, 3 poin).
8. **Pemanasan** (`<details>`): satu pertanyaan ringan, tanpa kunci jawaban,
   berbeda dari pertanyaan cek pemahaman di `.md`.
9. **Penutup** (`.next`): ajak balik ke terminal, ketik kabar ke mentor. Ada
   bagian kabur? Bilang saja.

Kerangka halaman (kicker, judul, titik progres, cap) sudah diurus `template.html`
dan `build-page.py`. Kamu hanya menulis fragmen isi, mulai dari `.goal`.

## Komponen
```
<div class="goal"><b>Setelah baca ini, kamu akan tahu:</b><ul><li>..</li></ul></div>
<h2>Judul bagian</h2>   <h3>Sub-judul</h3>
<div class="story"><p>..</p><ol class="pain"><li>..</li></ol></div>
<div class="terms"><div class="term"><b>Istilah</b><span>arti singkat</span></div></div>
<div class="flow"><div><b>1. Langkah</b>keterangan</div><div class="ar">→</div><div>..</div></div>
<pre><code>kode ... <span class="c"># komentar</span> ... <span class="h">sorotan</span></code></pre>
<table><tr><th>..</th></tr><tr><td>..</td></tr></table>
<div class="box bad"><b>Salah kaprah:</b> ..</div>
<div class="box good"><b>Solusi:</b> ..</div>
<details><summary>Pemanasan kecil</summary><p>..</p></details>
<div class="next"><b>Sudah selesai baca?</b> ..</div>
```
Di dalam `<pre><code>`, karakter `<` `>` `&` harus ditulis `&lt;` `&gt;` `&amp;`.
Tombol "Salin" ditambahkan otomatis ke setiap `<pre>`.

## Cara menulis
- Mulai dari cerita, lalu istilah, lalu cara kerja. Definisi setelah contoh.
- Satu paragraf, satu ide. Maksimal 4 kalimat.
- Analogi: satu, konkret, dari kehidupan sehari-hari. Beri tahu kapan analogi itu berhenti berlaku.
- Pakai contoh yang sama dengan modul (mis. `catalog-service`) supaya nyambung ke hands-on.
- Diagram cukup dari `.flow`, pohon teks di `<pre>`, atau tabel. Tidak perlu gambar.
- Jangan membocorkan jawaban cek pemahaman. Boleh membahas bahannya, bukan kuncinya.
