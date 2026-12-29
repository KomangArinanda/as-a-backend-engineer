# K4. Argumen Program [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kata yang ditulis sesudah nama class diterima program sebagai argumen, di dalam `args`. Data berubah tanpa mengubah kode.
- **Mekanisme:** Shell memecah baris pada spasi (modul 0-01), `java` menerima nama class, sisanya masuk ke `args` sebagai daftar teks bernomor mulai 0: `args[0]`, `args[1]`. `args.length` adalah jumlahnya. Mengambil nomor yang tidak ada menghentikan program dengan `ArrayIndexOutOfBoundsException`, jadi periksa jumlahnya dengan `if`. `"Halo, " + args[0]` menyambung teks.
- **Analogi:** Seperti mengisi nama pada formulir surat yang sama. Analogi berhenti di sini: program tidak tahu apakah isian itu memang nama.
- **Contoh konkret:** `java Sapa Rina` menampilkan `Halo, Rina!`.
- **Salah kaprah umum:** (1) "`args[1]` adalah argumen pertama." (2) "Ganti argumen perlu compile ulang." Tidak perlu.
- **Pendalaman:** [B] Argumen selalu berupa teks; mengubahnya menjadi angka dibahas di modul 0-03.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Untuk `java Hitung 10 > hasil.txt`, berapa nilai `args.length`, dan ke mana keluaran program pergi?
- **Pertanyaan varian:** Program hanya menjalankan bagian penggabungannya bila `args.length == 2`. Apa yang terjadi pada `java Hitung 5 5 5`?
- **Kriteria tuntas:** 1, hanya `10`; `>` dan `hasil.txt` diurus shell (0-01), jadi keluaran masuk ke berkas. Varian: `args.length` bernilai 3, bagian itu dilewati.
- **Jawaban keliru yang lazim:** "Ada tiga argumen."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program di bawah menampilkan `args[0] + args[1]`. Apa keluaran baris kedua untuk `java Hitung 3 4`?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-02/coba
  nano Hitung.java
  ```
  Isi berkasnya:
  ```
  public class Hitung {
      public static void main(String[] args) {
          System.out.println("jumlah argumen: " + args.length);
          if (args.length == 2) {
              System.out.println(args[0] + args[1]);
          }
      }
  }
  ```
  ```
  javac Hitung.java
  java Hitung 3 4
  java Hitung
  ```
- **Hasil diharapkan:** `jumlah argumen: 2` lalu `34` (teks disambung, bukan dijumlah); perintah terakhir `jumlah argumen: 0`.
- **Gerbang 2:** Mentee menjelaskan mengapa `34`, dan mengapa perintah terakhir tidak butuh `javac` lagi.
