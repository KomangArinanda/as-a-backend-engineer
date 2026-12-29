# Review hasil

Dijalankan dari `~/labs/dasar/0-06/tugas` sesudah tugas mandiri. Semua perintah **hanya membaca**.
Jangan menampilkan isi `kunci_lab`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Sistem operasi | `uname -s` | `Linux` (macOS: `Darwin`, TODO(verify)) |
| Skrip bisa dijalankan | `ls -l pekerja.sh` | tiga huruf sesudah `-` pertama adalah `rwx`; kelompok lainnya tidak punya `w` |
| Pengaturan | `grep '^export NAMA_PEKERJA=' env.sh` | satu baris |
| Process tercatat | `cat proses.txt` | satu baris berisi PID, PPID, user, dan `pekerja.sh` |
| Berhenti rapi | `tail -n 2 pekerja.log` | `<nama> mulai, PID <angka>` lalu `<nama> berhenti rapi` |
| Tidak tertinggal | `ps -ax -o pid,args \| grep '[p]ekerja.sh'` | tidak ada keluaran |
| Hak key | `ls -l kunci_lab kunci_lab.pub` | `-rw-------` dan `-rw-r--r--` |
| Fingerprint | `ssh-keygen -lf kunci_lab.pub` | satu baris diawali `256 SHA256:` |
| Tanda tangan | `ssh-keygen -Y check-novalidate -n latihan -s pesan.txt.sig < pesan.txt` | `Good "latihan" signature` |
| Tidak bocor | `grep -l 'PRIVATE KEY' catatan.txt env.sh proses.txt` | tidak ada keluaran |
| Catatan | `cat catatan.txt` | hanya `.pub` yang boleh dibagikan, dengan alasan |

Reviewer juga bertanya: nama apa yang tercatat di log dan dari mana asalnya, signal apa yang dikirim,
package mana yang menyediakan `ssh-keygen` di komputer itu, dan mengapa key tidak diletakkan di repo.
