# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-06/tugas`.

## Hasil akhir
Sebuah program latihan yang Anda nyalakan, periksa, dan hentikan dengan rapi, serta sepasang SSH key latihan
di folder lab.

## Persiapan
Ganti `<path-repo>` dengan path repo.
```
mkdir -p ~/labs/dasar/0-06/tugas
cd ~/labs/dasar/0-06/tugas
cp <path-repo>/modules/0-06-linux-dan-ssh/aset/pekerja.sh .
```
`pekerja.sh` adalah program kecil: ia mencatat `mulai` ke `pekerja.log`, lalu menunggu. Bila diminta
berhenti, ia mencatat `berhenti rapi`. Nama pekerjanya diambil dari environment variable `NAMA_PEKERJA`.

## Bagian A: permission dan pengaturan
1. Buat `pekerja.sh` bisa dijalankan sebagai `./pekerja.sh`, hanya dengan menambah hak bagi Anda.
2. Buat berkas `env.sh` berisi satu baris `export NAMA_PEKERJA="<nama Anda>"`, lalu muat ke terminal
   ini sehingga nilainya tetap ada sesudah perintah selesai.

## Bagian B: process
1. Nyalakan `./pekerja.sh` di background.
2. Temukan process-nya dengan `ps`, lalu simpan baris itu ke `proses.txt`. Petunjuk bentuk perintah:
   `ps -ax -o pid,ppid,user,args | grep '[p]ekerja.sh' > proses.txt`. Jelaskan tiap kolomnya.
3. Baca `pekerja.log`. Lalu hentikan process itu dengan cara yang memberinya kesempatan merapikan diri,
   dan buktikan bahwa ia berhenti rapi.

## Bagian C: SSH key latihan
1. Buat key bernama `kunci_lab` di folder `tugas` (bukan di `~/.ssh`), dengan passphrase latihan.
2. Buktikan bahwa private key bisa dipakai menandatangani dan public key-nya cocok:
   ```
   echo "saya pemilik kunci" > pesan.txt
   ssh-keygen -Y sign -f kunci_lab -n latihan pesan.txt
   ssh-keygen -Y check-novalidate -n latihan -s pesan.txt.sig < pesan.txt
   ```
   Server SSH memeriksa Anda dengan gagasan yang sama: bukti tanda tangan, bukan mengirim private key.
3. Ubah isi `pesan.txt`, ulangi baris terakhir saja, lalu jelaskan hasilnya.
   Sesudahnya kembalikan `pesan.txt` ke isi semula.
4. Buat `catatan.txt`: berkas mana yang boleh dibagikan, mana yang tidak, dan arti hak masing-masing.
   Jangan menyalin isi private key ke mana pun.

**Bila Anda punya VPS sendiri (opsional):** masuk dengan `ssh <user>@<alamat-vps>` memakai cara yang
sudah diberikan penyedianya. Jangan mengubah pengaturan server SSH. TODO(verify): tidak dijalankan.

## Petunjuk khusus modul
- `Permission denied` saat `./pekerja.sh`: "Apa kata `ls -l`?"
- Nama di log `tanpa-nama`: "Bagaimana Anda memuat `env.sh`? Terminal mana yang menyalakan programnya?"
- `ps` tidak menampilkan apa pun: "Apakah programnya masih hidup? Apa isi `pekerja.log`?"
- `No such file or directory` pada `check-novalidate`: "Di folder mana Anda, dan berkas `.sig` sudah dibuat?"
