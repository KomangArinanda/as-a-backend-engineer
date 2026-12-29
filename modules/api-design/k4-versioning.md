# K4. Versioning dan perubahan yang tidak merusak client [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Response adalah kontrak. Perubahan aditif biasanya aman; menghapus, mengganti nama, atau mengubah arti field merusak client.
- **Mekanisme:** Utamakan menambah field opsional. Bila harus merusak, sediakan bentuk lama dan baru bersamaan, tandai yang lama `deprecated`, umumkan tenggat, pantau pemakaiannya, baru hapus. Versi baru (misalnya `/api/v2/...`) dipakai bila bentuk lama tidak bisa dipertahankan.
- **Analogi:** Nomor angkot: rute lama tetap jalan selama rute baru diperkenalkan. Berhenti di sini: penumpang bisa bertanya, client lama tidak.
- **Contoh konkret:** Aplikasi ponsel yang sudah terpasang tidak diperbarui serentak dengan server.
- **Salah kaprah umum:** (1) "Compile server sukses, jadi client aman." (2) "Tinggal naikkan versi untuk setiap perubahan kecil."
- **Pendalaman:** [B] Versi di header atau media type; contract testing.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kebutuhan baru: pendaftaran acara (`POST`) harus menyertakan `nomorHp`. Aplikasi ponsel yang sudah terpasang belum mengirimnya. Rancang perubahan yang tidak merusaknya.
- **Pertanyaan varian:** Rekan ingin field `deskripsi` yang dulu selalu terisi sekarang boleh `null`. Aman atau tidak, dan apa yang Anda periksa?
- **Kriteria tuntas:** Field diterima sebagai opsional dulu, client baru mengisinya, pendaftar lama diminta melengkapi, baru diwajibkan sesudah tenggat (atau versi baru). Varian: tidak aman untuk client yang menganggap selalu ada; periksa pemakaian client, beri nilai bawaan atau versi baru.
- **Jawaban keliru yang lazim:** "Pasang saja `@NotBlank`, nanti aplikasi menyesuaikan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Field apa saja yang dibutuhkan aplikasi ponsel tiruan di lab ini?
- **Perintah:**
  ```
  cat $A/klien-lama.sh
  bash $A/klien-lama.sh | head -3
  ```
- **Hasil diharapkan:** Skrip hanya membaca `id` dan `judul`; tiga baris tampil berbentuk `id | judul`.
- **Gerbang 2:** Mentee menyebut field mana yang tidak boleh berubah tanpa rencana.
