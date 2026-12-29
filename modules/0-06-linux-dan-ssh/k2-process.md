# K2. Process dan Menghentikannya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Process adalah program yang sedang berjalan. Tiap process mempunyai nomor unik bernama PID, pemilik (user), dan induk (process yang menyalakannya).
- **Mekanisme:** Saat Anda mengetik perintah, shell membuat process baru. Akhiran `&` menjalankannya di background sehingga prompt langsung kembali. `ps` menampilkan daftar process. `kill <PID>` mengirim signal `TERM`, yaitu permintaan berhenti; program boleh merapikan diri dulu. `Ctrl`+`C` mengirim signal `INT` ke program di foreground. `kill -9` memaksa berhenti tanpa memberi kesempatan merapikan diri, jadi itu pilihan terakhir.
- **Analogi:** Resep adalah program, kegiatan memasak adalah process; satu resep dapat dimasak dua orang sekaligus. Analogi berhenti di sini: process tidak lelah dan dapat berjalan berhari-hari tanpa dilihat.
- **Contoh konkret:** `sleep 300 &` membuat process yang menunggu 300 detik.
- **Salah kaprah umum:** (1) "`kill` selalu berarti membunuh paksa." (2) "Menutup atau mengabaikan jendela berarti semua program pasti berhenti."
- **Pendalaman:** [S] Process di background dapat berhenti saat sesi SSH ditutup; menjalankan layanan yang awet memakai pengelola layanan seperti systemd, di luar modul ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah program latihan membuat berkas penanda `sedang-jalan` saat mulai dan menghapusnya saat diminta berhenti. Teman menghentikannya dengan `kill -9`, lalu program menolak menyala karena "sudah jalan". Mengapa?
- **Pertanyaan varian:** Program yang Anda nyalakan di terminal A terus menulis berkas. Anda menekan `Ctrl`+`C` di terminal B. Apa yang terjadi, dan apa yang Anda lakukan?
- **Kriteria tuntas:** `-9` memutus seketika sehingga program tidak sempat menghapus penanda; `TERM` memberi kesempatan itu. Varian: tidak berhenti, sebab `Ctrl`+`C` hanya sampai ke foreground terminal B; cari PID dengan `ps`, lalu `kill` PID itu.
- **Jawaban keliru yang lazim:** "Penandanya rusak karena komputernya lambat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Anda menjalankan `sleep 300 &` dua kali. Berapa process yang tampil, dan apa yang terjadi pada yang pertama bila yang kedua dihentikan?
- **Perintah:**
  ```
  sleep 300 &
  A=$!
  sleep 300 &
  B=$!
  ps -p $A,$B -o pid,args
  kill $B
  ps -p $A,$B -o pid,args
  kill $A
  ```
- **Hasil diharapkan:** Shell mencetak dua nomor seperti `[1] 12345` (angka berbeda). `ps` pertama menampilkan dua baris `sleep 300`, yang kedua hanya satu (PID `A`). `$!` berarti PID program background terakhir. Shell mungkin mencetak `Terminated`.
- **Gerbang 2:** Mentee menunjuk PID mana yang tersisa dan mengapa.
