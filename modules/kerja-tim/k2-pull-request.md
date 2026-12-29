# K2. Pull request [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *pull request* (PR) adalah usulan menggabungkan satu branch ke branch lain, disertai penjelasan dan tempat berdiskusi, sebelum penggabungan dilakukan.
- **Mekanisme:** penulis push branch, membuka PR dari branch itu ke `main`, menulis judul dan deskripsi, meminta peninjau, menambah commit bila diminta (PR ikut diperbarui), lalu PR di-merge. PR adalah fitur layanan seperti GitHub, bukan perintah `git`. Di lab, isi PR ditiru dengan `git log main..branch`, `git diff main...branch`, dan berkas deskripsi.
- **Analogi:** proposal kegiatan yang dibaca pengurus sebelum dana keluar. Bedanya: proposal PR berisi perubahannya sendiri, bukan hanya rencana.
- **Salah kaprah umum:** (1) "PR sama dengan `git pull`." (2) "PR baru dibuat bila semuanya sempurna." (3) "Diff sudah menjelaskan sendiri, deskripsi tidak perlu."
- **Pendalaman:** [S] Di GitHub, PR yang belum siap ditandai sebagai *draft*.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman membuka PR di aplikasi presensi: judul `fix`, deskripsi kosong, 30 berkas berubah, sebagian memperbaiki bug tanggal dan sebagian mengganti tata letak. Anda diminta meninjau. Apa yang Anda minta darinya, dan mengapa?
- **Pertanyaan varian:** PR lain hanya mengubah satu baris. Apakah deskripsinya masih perlu? Isinya apa?
- **Kriteria tuntas:** meminta PR dipecah per tujuan dan deskripsi yang memuat apa yang berubah, alasannya, serta cara mencobanya; alasannya peninjau tidak bisa menilai kebenaran tanpa tahu maksud. Varian: perlu, terutama alasan dan cara mencoba.
- **Jawaban keliru yang lazim:** "Saya setujui saja karena ia yang paling tahu kodenya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah `main` mendapat commit baru, apakah `git diff main...fitur` menampilkan perubahan dari `main` itu?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/kerja-tim/coba-k2
  cd ~/labs/dasar/kerja-tim/coba-k2
  git init -q -b main
  git config user.name "Anda"
  git config user.email anda@example.com
  echo satu > a.txt && git add a.txt && git commit -m "Awal"
  git switch -c fitur
  echo dua > b.txt && git add b.txt && git commit -m "Tambah b"
  git switch main
  echo tiga > c.txt && git add c.txt && git commit -m "Tambah c"
  git log --oneline main..fitur
  git diff --stat main...fitur
  ```
- **Hasil diharapkan:** `log` hanya memuat `Tambah b`; `diff` hanya memuat `b.txt`. Perubahan `c.txt` di `main` tidak ikut.
- **Gerbang 2:** Mentee menjelaskan bahwa tiga titik membandingkan `fitur` dengan titik tempat ia bercabang, yaitu yang memang diusulkan.
