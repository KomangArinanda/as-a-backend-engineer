# K5. Compose [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Compose menyalakan beberapa container dari satu berkas `compose.yaml`. Tiap entri di `services` menjadi container beserta port, environment variable, dan volumenya. Semua masuk ke satu jaringan milik project.
- **Mekanisme:** `docker compose up -d` membaca berkas, membuat jaringan, volume, dan container yang belum ada atau pengaturannya berubah. Di jaringan itu, nama service dapat dipakai sebagai alamat. `depends_on` mengatur urutan menyalakan. Nama volume diawali nama project.
- **Analogi:** Daftar susunan panggung: siapa tampil, alatnya apa, dan terhubung ke mana. Analogi berhenti di sini: Compose hanya mengurus container di satu komputer.
- **Contoh konkret:** service `klien` menjalankan `redis-cli -h db ping` ke service `db`.
- **Salah kaprah umum:** (1) "`docker compose up` selalu membangun ulang image." Gunakan `--build` bila kode berubah. (2) "`depends_on` menjamin database sudah siap menerima request."
- **Pendalaman:** [S] `docker compose down` menghapus container dan jaringan; dengan `-v`, volume ikut terhapus. [S] Redis adalah penyimpan data sederhana yang dipakai di lab ini sebagai database.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di lab, service `db` tidak memiliki `ports`, tetapi aplikasi tetap bisa menyimpan ke sana. Rekan ingin menambahkan `ports` agar "aplikasi bisa mengaksesnya". Apa jawaban Anda, dan apa akibatnya bila tetap ditambahkan?
- **Pertanyaan varian:** Aplikasi memakai `db` sebagai alamat database. Mengapa alamat `db` itu tidak bisa Anda pakai dari terminal komputer Anda sendiri?
- **Kriteria tuntas:** Antarcontainer berbicara lewat jaringan project tanpa `ports`; `ports` hanya untuk akses dari luar, sehingga menambahkannya justru membuka database ke komputer (atau jaringan) tanpa kebutuhan. Varian: nama service hanya dikenal di jaringan container, bukan di komputer.
- **Jawaban keliru yang lazim:** "Semua service harus punya `ports`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Service `klien` menghubungi `db` tanpa alamat IP dan tanpa `ports`. Bisakah ia mendapat jawaban?
- **Perintah:** buat `compose.yaml` di folder `coba`:
  ```
  name: coba-compose
  services:
    db:
      image: redis:alpine
      mem_limit: 128m
    klien:
      image: redis:alpine
      mem_limit: 64m
      command: ["redis-cli", "-h", "db", "ping"]
      depends_on:
        - db
  ```
  ```
  cd ~/labs/docker-dasar/coba
  docker compose run --rm klien
  docker compose ps
  docker compose down
  ```
- **Hasil diharapkan:** `PONG` (bila muncul `Could not connect`, database belum siap; ulangi perintahnya). `ps` menampilkan `db` yang masih jalan. `down` menghapusnya. TODO(verify): `down` tidak dijalankan saat modul ditulis.
- **Gerbang 2:** Mentee menjelaskan bahwa `db` adalah nama service.
