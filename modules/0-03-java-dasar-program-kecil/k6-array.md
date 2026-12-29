# K6. Array [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Array menyimpan sejumlah tetap nilai bertipe sama di bawah satu nama.
- **Mekanisme:** `int[] a = {1, 2, 3};` atau `new int[3]` (berisi 0). Index mulai 0, terakhir `length - 1`. Loop `for (int i = 0; i < a.length; i++)` mengunjungi semuanya. Index di luar itu lolos `javac` tetapi menghentikan program dengan `ArrayIndexOutOfBoundsException`. Nomor yang dihitung manusia mulai dari 1, program yang menerjemahkannya.
- **Analogi:** Loker bernomor. Analogi berhenti di sini: array satu tipe dan panjangnya tetap.
- **Contoh konkret:** `harga[harga.length - 1]` adalah elemen terakhir.
- **Salah kaprah umum:** (1) "Index terakhir sama dengan `length`." (2) "Array memanjang sendiri."
- **Pendalaman:** [B] Daftar yang bisa bertambah (`List`) dibahas di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Array `suhu` menyimpan 7 hari. Bagaimana mencetaknya dari hari terakhir ke hari pertama? Sebutkan awal, syarat, dan langkah loop-nya.
- **Pertanyaan varian:** Array kosong `int[] a = new int[0];`. Berapa `length`-nya, dan index mana yang sah?
- **Kriteria tuntas:** `int i = suhu.length - 1; i >= 0; i--`. Varian: 0, tidak ada index yang sah.
- **Jawaban keliru yang lazim:** "Mulai dari `suhu.length`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa keluaran program di bawah?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Hari.java
  ```
  Isi berkasnya:
  ```
  public class Hari {
      public static void main(String[] args) {
          String[] hari = {"Senin", "Selasa", "Rabu"};
          System.out.println(hari[1]);
          System.out.println(hari.length);
          System.out.println(hari[hari.length - 1]);
      }
  }
  ```
  ```
  javac Hari.java
  java Hari
  ```
- **Hasil diharapkan:** `Selasa`, `3`, `Rabu`.
- **Gerbang 2:** Mentee menyebut index tiap nama hari.
