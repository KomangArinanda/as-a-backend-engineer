# Panduan halaman materi untuk pemula (template v2)

Pembaca: mahasiswa semester 2 yang belum pernah mendengar topiknya (`protocol/audience.md`).
Jangan mengandaikan apa pun.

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

## Studi kasus (sesudah Salah kaprah, sebelum Rangkuman)
`<h2>Studi kasus: ...</h2>` dengan `<h3>` berurutan: Laporan, Kode yang berjalan, Gejala, kuis tebak,
lalu di dalam `.reveal`: Penyelidikan, Akar masalah, Perbaikan, Bukti, Pelajaran.
- Teori dan istilah tetap utuh. Cerita **tidak menggantikan** penjelasan konsep.
- Cerita boleh rekaan. Keluaran, angka, dan perbaikan wajib hasil menjalankan sungguhan.

## Kedalaman
Sekitar 800 kata inti, ditambah studi kasus. Tiap langkah mekanisme menjawab "kenapa", ada satu contoh
yang ditelusuri dari awal sampai akhir, dan salah vs benar berdampingan.

## Nasihat robot Bit
`<aside class="bot"><p><b>Bit:</b> ..</p></aside>`, ditaruh tepat sesudah bagian yang dibahasnya.
- Maksimal 5 per halaman, 1-2 kalimat.
- Hanya merangkum hal yang **sudah ada** di konsep itu. Bukan materi baru.
- Tidak membocorkan jawaban kuis atau cek pemahaman, jadi jangan diletakkan sebelum kuisnya.

## Robot penyemangat Pip
Gambarnya otomatis dari template; jangan menulisnya di fragmen. Pesannya mengikuti section:
isi `<h2 data-pip="..">` dengan semangat yang menyebut hal di section itu (1 kalimat).
Pip menyemangati, Bit menasihati. Jangan membocorkan jawaban kuis. Tanpa `data-pip`, dipakai pesan umum.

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
<div class="quiz"><b>Tebak dulu:</b> ..<div class="opts">
  <button type="button" data-ok="0">..</button><button type="button" data-ok="1">..</button>
</div><p class="why">..</p></div>
<div class="reveal">hasil nyata, terbuka sesudah menjawab</div>
<div class="stepper"><div class="lanes"><span class="nk">Klien</span><span class="arrow"></span><span class="ns">Server</span></div>
  <ol><li data-a="k" data-s="→">..</li><li data-a="s" data-s="←">..</li></ol>
  <div class="ctl"><button type="button" data-d="-1">‹ Mundur</button><span class="n"></span><button type="button" data-d="1">Lanjut ›</button></div></div>
```
Daftar isi, garis progres, tombol Salin, dan mode terang/gelap sudah otomatis dari template.
Diagram per langkah hanya untuk urutan yang tidak terlihat (request, thread, transaksi, retry).
Jangan menambah simulator.
Di dalam `<pre><code>`, karakter `<` `>` `&` harus ditulis `&lt;` `&gt;` `&amp;`.
Tombol "Salin" ditambahkan otomatis ke setiap `<pre>`.

## Cara menulis
- Mulai dari cerita, lalu istilah, lalu cara kerja. Definisi setelah contoh.
- Satu paragraf, satu ide. Maksimal 4 kalimat.
- Analogi: satu, konkret, dari kehidupan sehari-hari. Beri tahu kapan analogi itu berhenti berlaku.
- Pakai contoh yang sama dengan modul (mis. `catalog-service`) supaya nyambung ke hands-on.
- Diagram cukup dari `.flow`, pohon teks di `<pre>`, atau tabel. Tidak perlu gambar.
- Jangan membocorkan jawaban cek pemahaman. Boleh membahas bahannya, bukan kuncinya.
