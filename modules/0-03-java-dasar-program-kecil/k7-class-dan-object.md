# K7. Class dan Object [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Class adalah rancangan data (field) dan method; object adalah hasil `new` dari rancangan itu dengan isi sendiri.
- **Mekanisme:** `Barang b = new Barang(); b.harga = 4000;`. Titik mengakses milik object. Field baru bernilai awal (`0`, `false`, `null`). Method tanpa `static` bekerja pada field object yang memanggilnya. Menulis tipe di depan nama di dalam method membuat variable baru, bukan mengubah field. Dalam satu berkas, hanya class bernama sama dengan berkas yang `public`.
- **Analogi:** Formulir kosong dan formulir terisi. Analogi berhenti di sini: object juga punya method.
- **Contoh konkret:** Array `Barang[]` menyimpan nama dan harga berpasangan.
- **Salah kaprah umum:** (1) "Class sudah berisi data." (2) "Semua object berbagi field."
- **Pendalaman:** [B] Constructor, `record`, dan interface dibahas di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi perpustakaan mencatat judul, penulis, dan status dipinjam untuk 100 buku. Rancang class-nya, dan sebut berapa class dan object yang ada.
- **Pertanyaan varian:** `Barang[] d = new Barang[3]; d[0].nama = "Teh";` lolos `javac`. Apa yang terjadi saat dijalankan, dan apa yang kurang?
- **Kriteria tuntas:** Satu class `Buku` dengan `String judul`, `String penulis`, `boolean dipinjam`; 100 object. Varian: `NullPointerException`, sebab array baru berisi `null`, belum ada object; tulis `d[0] = new Barang();` lebih dulu.
- **Jawaban keliru yang lazim:** "Seratus class" atau "`new Barang[3]` membuat tiga barang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa keluaran program di bawah?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Kandang.java
  ```
  Isi berkasnya:
  ```
  public class Kandang {
      public static void main(String[] args) {
          Kucing a = new Kucing();
          a.nama = "Mimi";
          Kucing b = new Kucing();
          b.nama = "Koko";
          a.sapa();
          b.sapa();
      }
  }

  class Kucing {
      String nama;

      void sapa() {
          System.out.println("Meong, saya " + nama);
      }
  }
  ```
  ```
  javac Kandang.java
  java Kandang
  ```
- **Hasil diharapkan:** `Meong, saya Mimi` lalu `Meong, saya Koko`.
- **Gerbang 2:** Mentee menunjuk mana class, mana object, dan mana field.
