# Menulis atau mengubah modul

- Gunakan `maintainer/templates/module/` (package, salin ke `modules/<id>-<slug>/` di root repo). Jangan menambah atau menghapus bagian bakunya.
- Satu berkas maksimal 200 baris, berupa kerangka padat. Pengembangan dan variasi
  dilakukan agen saat sesi. 2–10 konsep per modul, dengan syarat: satu kelompok yang masuk akal, `est_time` sekitar 300 menit atau kurang, dan semua konsep muat dalam satu tugas mandiri dan satu skenario Break-it. Kalau tidak, pecah.
- Tiap konsep [W] harus lengkap: inti, mekanisme, analogi, salah kaprah, cek
  pemahaman (pertanyaan, **pertanyaan varian**, **kriteria tuntas**), dan hands-on
  (prediksi, perintah, hasil). Tiap modul punya satu **pertanyaan transfer** di Debrief.
- Akhir tiap track punya modul `N-99-checkpoint` (gerbang 4) dari template yang sama.
  Tangga petunjuk dan kunci jawaban tidak boleh ada di `lab.md`: taruh di `petunjuk-mentor.md` (hanya mentor) agar mentee yang membuka `lab.md` tidak melihatnya.
- Tiap modul wajib punya minimal satu skenario Break-it.
- Tulis fakta yang sudah diverifikasi. Tandai `TODO(verify)` untuk yang belum.
- **Catatan mentor** hanya diisi mentor manusia. Agen menyisakan `TODO(mentor)`.
- Pembacanya mahasiswa semester 2 (`protocol/audience.md`): jelaskan tiap istilah sebelum dipakai, mulai dari masalah sehari-hari, jangan mengandaikan pengalaman kerja. Urutan penjelasan mengikuti `protocol/explain.md`.
- "Pertanyaan pemantik" tidak boleh menuntut pengetahuan yang belum diajarkan.
- Total materi harus muat di `timeline.md`. Modul baru menyebut fasenya.
- Tulis dengan suara di `protocol/voice.md` (dibaca mentee, jadi sapaan "kamu", kalimat pendek, aktif).
- Bahasa dokumen: Indonesia. Istilah teknis tetap bahasa Inggris.
- Jangan menulis versi tool di modul. Rujuk "Versi referensi" di `README.MD`.
- Pakai istilah mentoring: mentee, sesi, penjelasan, hands-on, review, debrief.
- Jalankan `maintainer/skills/lint-module/lint.sh modules/<id>-<slug>` sebelum menandai modul `tested`.
- Isi `env` di frontmatter. `env: vps` berarti lab memerlukan VPS. `env: any`
  berarti bisa di laptop atau VPS: perintah yang tidak portabel (instalasi paket,
  `ss`, `sed -i`) wajib diberi variasi per OS (Linux/VPS, macOS) atau diganti
  yang portabel (mis. `sed -i.bak`). Windows diarahkan ke WSL2. Modul `vps`
  tetap boleh dipelajari konsepnya tanpa VPS, hanya hands-on yang menunggu.
- Jalankan `make-catalog.sh` setelah menambah atau mengubah frontmatter modul.
- Sesudah menambah halaman atau mengubah judulnya, `git add` modulnya lalu jalankan
  `maintainer/skills/lint-module/make-home.py` dan commit `index.html`.
- Modul baru wajib diberi baris di `jalur.md` (urutan belajar dan level `core`, `intermediate`, `advanced`). Nomor hanya ID tetap,
  bukan urutan. Periksa dengan `maintainer/skills/lint-module/jalur.py`.
- Konsep yang levelnya di bawah modulnya dicatat di `level-konsep.md`.
- Tiap konsep wajib punya halaman materi `pages/<nama-k>.html`. Buat dengan skill `build-lesson`, jangan menulis HTML dari nol. Cap waktu, commit dasar, dan hash sumber dipasang otomatis.
