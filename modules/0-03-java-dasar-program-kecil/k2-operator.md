# K2. Operator [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Operator menghitung (`+ - * / %`), membandingkan (`== != < > <= >=`), dan menggabungkan syarat (`&& || !`).
- **Mekanisme:** `* / %` didahulukan, lalu `+ -`, dari kiri ke kanan; kurung paling dulu. `int / int` membuang pecahan; bila salah satu sisi `double`, pecahan dipertahankan. `+` dengan teks berarti menyambung. Perbandingan menghasilkan `boolean`. `total += x` sama dengan `total = total + x`.
- **Analogi:** Tombol kalkulator. Analogi berhenti di pembagian bilangan bulat.
- **Contoh konkret:** `17 / 5` menghasilkan `3`, `17 % 5` menghasilkan `2`.
- **Salah kaprah umum:** (1) "Pecahan dibulatkan." Dibuang. (2) "`=` sama dengan `==`."
- **Pendalaman:** [S] Isi `String` dibandingkan dengan `.equals`; alasannya di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah video berdurasi 135 detik. Bagaimana menampilkannya sebagai "menit dan sisa detik" dengan operator yang Anda pelajari?
- **Pertanyaan varian:** Syarat promo: belanja minimal 30000 dan hari Jumat, atau membawa kupon. Tulis kondisinya dengan variable `belanja`, `jumat`, `kupon`.
- **Kriteria tuntas:** `135 / 60` = 2 menit, `135 % 60` = 15 detik. Varian: `(belanja >= 30000 && jumat) || kupon`, dan mentee bisa menjelaskan arti kurungnya.
- **Jawaban keliru yang lazim:** "`135 / 60` = 2,25, ambil angka belakangnya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa keluaran tiap baris program di bawah?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Telur.java
  ```
  Isi berkasnya:
  ```
  public class Telur {
      public static void main(String[] args) {
          int telur = 40;
          System.out.println(telur / 12);
          System.out.println(telur % 12);
          System.out.println(telur / 12.0);
          System.out.println("Isi: " + 1 + 2);
      }
  }
  ```
  ```
  javac Telur.java
  java Telur
  ```
- **Hasil diharapkan:** `3`, `4`, `3.3333333333333335`, `Isi: 12`.
- **Gerbang 2:** Mentee menjelaskan arti `3` dan `4` sebagai lusin dan sisa butir.
