# K4. Loop [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Loop mengulang blok selama syaratnya `true`.
- **Mekanisme:** `for (awal; syarat; naik)`: awal sekali, lalu periksa syarat, jalankan isi, naikkan, periksa lagi. `while (syarat)` dipakai bila jumlah putaran belum diketahui. Penampung hasil (misalnya `total`) dibuat sebelum loop. Syarat yang tidak pernah `false` membuat loop tanpa akhir; hentikan dengan `Ctrl`+`C`.
- **Analogi:** Lari keliling lapangan sambil menghitung. Analogi berhenti di sini: komputer tidak lelah.
- **Contoh konkret:** `for (int i = 1; i <= 3; i++)` berputar tiga kali.
- **Salah kaprah umum:** (1) "`<` dan `<=` hampir sama." Beda satu putaran. (2) "Loop tahu kapan berhenti."
- **Pendalaman:** [S] `break`, `continue`, dan for-each tidak diperlukan di modul ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Apa yang dicetak `for (int i = 10; i > 0; i -= 3) { System.out.println(i); }`?
- **Pertanyaan varian:** `int saldo = 10000; while (saldo != 0) { saldo -= 3000; }` Apa yang terjadi, dan syarat apa yang lebih tepat?
- **Kriteria tuntas:** 10, 7, 4, 1. Varian: saldo melewati 0 (1000 lalu -2000) sehingga tidak berhenti; pakai `saldo >= 3000`.
- **Jawaban keliru yang lazim:** "Berhenti saat saldo habis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program di bawah menjumlahkan angka. Berapa hasil yang tampil?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Jumlah.java
  ```
  Isi berkasnya:
  ```
  public class Jumlah {
      public static void main(String[] args) {
          int total = 0;
          for (int i = 1; i <= 5; i++) {
              total += i;
          }
          System.out.println(total);
      }
  }
  ```
  ```
  javac Jumlah.java
  java Jumlah
  ```
- **Hasil diharapkan:** `15`.
- **Gerbang 2:** Mentee menyebut nilai `i` dan `total` di tiap putaran.
