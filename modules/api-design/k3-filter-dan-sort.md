# K3. Filter dan sort yang aman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Client boleh memilih saringan dan urutan hanya dari daftar yang server sediakan (**allowlist**).
- **Mekanisme:** Teks dari query string dicocokkan dengan daftar tetap, lalu diterjemahkan server menjadi urutan atau nilai enum. Nilai di luar daftar dijawab `400`. Nilai saringan dikirim sebagai parameter query, tidak pernah disambung ke teks SQL. `size` dibatasi.
- **Analogi:** Menu kantin: Anda memilih dari menu, tidak masuk ke dapur. Berhenti di sini: menu juga harus menyebut pilihannya lewat dokumentasi.
- **Contoh konkret:** Meneruskan nama properti dari client ke `Sort` membuat nama yang salah menjadi `500`, dan kolom apa pun bisa dipakai mengurutkan.
- **Salah kaprah umum:** (1) "Sudah memakai ORM, jadi urutan dari client pasti aman." (2) "Nilai salah diabaikan saja."
- **Pendalaman:** [S] Tiap urutan yang diizinkan perlu index bila datanya besar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Endpoint tagihan hanya menerima saringan `mahasiswaId` berupa angka, dan nilai selain angka sudah dijawab `400`. Rekan menyatakan filternya aman. Apa yang belum diperiksa?
- **Pertanyaan varian:** Client mengirim `?status=SELESI` (salah ketik) dan server menjawab semua data tanpa saringan. Apa risikonya dan apa jawaban yang lebih baik?
- **Kriteria tuntas:** Allowlist memeriksa bentuk nilai, bukan hak: pengguna bisa mengisi id milik orang lain; server harus membatasi data menurut identitas yang login. Varian: client mengira data sudah tersaring lalu bertindak atas data yang salah; jawab `400`.
- **Jawaban keliru yang lazim:** "Aman, karena inputnya sudah divalidasi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kerangka belum membaca `kategori` dan `urut`. Berapa baris yang kembali untuk permintaan di bawah?
- **Perintah:**
  ```
  api '/api/pengumuman?kategori=BEASISWA&urut=judul' | grep -o '"id"' | wc -l
  pm -c "SELECT count(*) FROM pengumuman WHERE kategori = 'BEASISWA'"
  ```
- **Hasil diharapkan:** API mengembalikan **semua** baris (30 pada data asli, lebih bila Anda sudah menambah), sedangkan database menyebut hanya sekitar sepertiganya BEASISWA. Parameter yang diabaikan diam-diam adalah masalah yang akan Anda perbaiki di lab.
- **Gerbang 2:** Mentee menyatakan bahwa `200` belum berarti saringan bekerja.
