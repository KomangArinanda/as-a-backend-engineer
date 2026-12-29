# Petunjuk berjenjang dan kunci 0-99 (hanya untuk mentor)

Mentee tidak membuka berkas ini sebelum selesai. Buka satu tingkat saja, sesudah mentee mencoba sendiri
dan macet dua kali pada masalah yang sama. **Level 1 dan 2 boleh; level 3 berarti gerbang belum lulus
untuk masalah itu** (catat di `progress.md`). Jangan menyebut nama temuan.

| Temuan | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| T1 | "Apa yang ditolak: membaca, mengubah, atau menjalankan?" | "Lihat `ls -l`, lalu ingat modul 0-06." | "`chmod u+x jalankan.sh`, lalu commit." |
| T2 | "Pesan paling atas menyebut baris berapa?" | "Untuk pesan kedua: tipe apa yang dikirim, tipe apa yang diminta?" | "Titik koma di `BERKAS`; `nomor` seharusnya `int`." |
| T3 | "Program mencari di mana, dan apa isi tempat itu?" | "Apa yang dicatat `git log --stat` tentang berkas itu?" | "Kembalikan ke `data/` dengan `mv`, lalu `git add -A`." |
| T4 | "Address mana yang sudah dipakai? Siapa yang menjawab di sana?" | "Cari program yang mendengar (modul 0-05), periksa dengan `ps`." | "`kill` PID `PapanLama`." |
| T5 | "Bandingkan layar dengan berkas data, baris demi baris." | "Coba tambah satu baris data. Baris mana yang tidak muncul?" | "Batas loop di `susun` berlebih `- 1`." |
| T6 | "Apa isi clone baru yang tidak Anda tulis sendiri?" | "Jalankan `git ls-files` dan bandingkan dengan aturan nomor 5." | "`git rm --cached`, lalu `.gitignore`." |

## Kunci temuan
- **T1 Permission.** `jalankan.sh` ter-commit tanpa hak `x`: `./jalankan.sh: Permission denied`.
  `sh jalankan.sh` hanya jalan memutar. `chmod 777` ditolak. Perubahan mode harus ikut di-commit.
- **T2 Compile.** Titik koma hilang (`';' expected`), lalu `incompatible types: int cannot be converted to
  String`. Perbaikan: titik koma; field dan parameter `nomor` di class `Pengumuman` menjadi `int`. Cara
  lain yang menghasilkan teks yang sama juga sah.
- **T3 Folder.** Commit "Rapikan folder" memindahkan `data/pengumuman.txt` ke `arsip/`. Perbaikan:
  `mkdir data`, `mv arsip/pengumuman.txt data/`, `git add -A`. Mengubah `BERKAS` menjadi `arsip/...`
  melanggar aturan nomor 4.
- **T4 Port.** Process `PapanLama` sudah mendengar di `127.0.0.1:58995`: `BindException`, dan `curl`
  menjawab `PAPAN LAMA`. Perbaikan: periksa dengan `ss -tlnp` (macOS `lsof -nP -iTCP:58995 -sTCP:LISTEN`,
  TODO(verify)) dan `ps -p <PID> -o pid,user,args`, lalu `kill <PID>`. Mengganti port melanggar aturan 2.
- **T5 Hasil salah.** Loop penyusun berhenti di `daftar.length - 1`, sehingga pengumuman terakhir hilang
  tanpa error.
- **T6 Git.** `Papan.class` lama ter-commit dan tidak ada `.gitignore`. Jebakan: `git add -A` sesudah
  compile ikut mencatat `Pengumuman.class`. Perbaikan: `git rm --cached '*.class'`, `.gitignore` berisi
  `*.class`, commit, push.

Urutan yang biasanya ditemui: T1, T2, T3, T4, T5. T6 baru terlihat bila mentee memeriksa apa yang dicatat.
