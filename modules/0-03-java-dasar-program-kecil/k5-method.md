# K5. Method [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Method adalah langkah yang diberi nama: menerima data lewat parameter dan dapat mengembalikan hasil.
- **Mekanisme:** `static int hitung(int a, int b) { return a * b; }` ditulis di dalam class, di luar `main`. Ia berjalan hanya saat dipanggil; argumen dicocokkan menurut urutan. `return` menyerahkan nilai dan keluar. `void` tidak mengembalikan apa pun. Variable di dalam method tidak terlihat dari method lain.
- **Analogi:** Resep. Analogi berhenti di sini: method tidak bisa mengambil variable milik method lain.
- **Contoh konkret:** `int teh = hitungTotal(4000, 3);`
- **Salah kaprah umum:** (1) "Ditulis berarti dijalankan." (2) "`println` sama dengan `return`."
- **Pendalaman:** [B] Bagaimana nilai disalin saat dikirim ke method dibahas di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Buat method yang menjawab apakah seseorang cukup umur (minimal 17). Apa tipe kembalian, parameter, isinya, dan cara memakainya di `if`?
- **Pertanyaan varian:** Di dalam method, sesudah `return n;` ada baris `System.out.println(n);`. Menurut Anda kapan baris itu berjalan, dan apa sikap `javac`?
- **Kriteria tuntas:** `static boolean cukupUmur(int umur) { return umur >= 17; }`, dipakai `if (cukupUmur(u))`. Varian: tidak akan pernah berjalan, dan `javac` menolak dengan `unreachable statement`.
- **Jawaban keliru yang lazim:** "Method harus mencetak ya atau tidak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa baris yang tampil, dan apa isinya?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Kali.java
  ```
  Isi berkasnya:
  ```
  public class Kali {
      static int ganda(int n) {
          return n * 2;
      }

      public static void main(String[] args) {
          ganda(5);
          System.out.println(ganda(ganda(3)));
      }
  }
  ```
  ```
  javac Kali.java
  java Kali
  ```
- **Hasil diharapkan:** satu baris, `12`.
- **Gerbang 2:** Mentee menjelaskan ke mana hasil `ganda(5)` pergi (tidak dipakai).
