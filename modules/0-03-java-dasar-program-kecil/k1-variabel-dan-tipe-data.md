# K1. Variable dan Tipe Data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Variable adalah tempat bernama untuk satu nilai. Tipe (`int`, `double`, `boolean`, `String`) menentukan isi yang boleh disimpan dan apa yang bisa dilakukan padanya.
- **Mekanisme:** `int harga = 2000;` adalah deklarasi sekaligus assignment. `=` menghitung sisi kanan lalu menyimpannya ke kiri. Mengganti isi tidak menyebut tipe lagi. Tipe yang tidak cocok ditolak `javac`. Argumen program berupa teks; `Integer.parseInt` mengubahnya menjadi `int`, dan teks yang bukan bilangan bulat menghentikan program dengan `NumberFormatException`.
- **Analogi:** Kotak berlabel. Analogi berhenti di sini: membaca variable tidak mengosongkannya.
- **Contoh konkret:** `int total = harga * jumlah;`
- **Salah kaprah umum:** (1) "`\"2000\"` sama dengan `2000`." (2) "Variable menyimpan rumus." Ia menyimpan hasil saat baris itu dijalankan.
- **Pendalaman:** [B] Ada tipe angka lain dan batas ukuran; dibahas di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `int stok = 5; stok = stok - 2; stok = stok * stok;` Berapa isi `stok` sesudah tiap baris?
- **Pertanyaan varian:** Anda ingin menukar isi `a` dan `b`. Mengapa `a = b; b = a;` gagal, dan apa perbaikannya?
- **Kriteria tuntas:** 5, lalu 3, lalu 9. Varian: sesudah `a = b`, isi lama `a` hilang sehingga keduanya sama; simpan dulu ke variable ketiga (`int t = a; a = b; b = t;`).
- **Jawaban keliru yang lazim:** "Baris kedua dan ketiga adalah persamaan yang tidak mungkin."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program di bawah dijalankan dengan `java Umur 19`. Apa isi ketiga baris keluarannya?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Umur.java
  ```
  Isi berkasnya:
  ```
  public class Umur {
      public static void main(String[] args) {
          String teks = args[0];
          int umur = Integer.parseInt(teks);
          System.out.println(teks + umur);
          System.out.println(umur + umur);
          umur = umur + 1;
          System.out.println(teks + " lalu " + umur);
      }
  }
  ```
  ```
  javac Umur.java
  java Umur 19
  ```
- **Hasil diharapkan:** `1919`, `38`, `19 lalu 20`.
- **Gerbang 2:** Mentee menunjuk variable mana bertipe teks dan mana angka, lalu menjelaskan bedanya pada `+`.
