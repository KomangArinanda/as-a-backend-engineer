# K3. Percabangan if [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `if` menjalankan satu blok hanya bila kondisinya `true`; `else` untuk sisanya.
- **Mekanisme:** Rangkaian `if / else if / else` diperiksa dari atas dan hanya cabang benar pertama yang dijalankan, jadi kondisi ketat ditaruh di atas. Kurawal, bukan indentasi, menentukan isi blok; tanpa kurawal hanya satu perintah yang termasuk. Variable yang dibuat di dalam blok tidak dikenal di luarnya.
- **Analogi:** Persimpangan jalan. Analogi berhenti di sini: program tidak bisa putar balik.
- **Contoh konkret:** `if (umur < 12) { harga = 10000; }`
- **Salah kaprah umum:** (1) "Yang menjorok pasti termasuk `if`." (2) "Semua cabang yang benar dijalankan."
- **Pendalaman:** [B] `switch` dibahas di modul 2-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Saldo 10000, harga 7000. Kode: `if (saldo >= harga) { saldo -= harga; }` lalu `if (saldo < harga) { System.out.println("Saldo kurang"); }`. Apa yang dilihat pembeli, dan bagaimana memperbaikinya?
- **Pertanyaan varian:** Dua `if` terpisah: `nilai >= 75` mencetak `Lulus`, `nilai >= 60` mencetak `Remedial`. Apa yang tampil untuk nilai 80, dan bagaimana agar hanya satu yang tampil?
- **Kriteria tuntas:** Pembelian berhasil (saldo 3000) tetapi tetap tampil `Saldo kurang`, sebab `if` kedua memeriksa saldo baru; jadikan `else`. Varian: keduanya tampil; sambung dengan `else if`.
- **Jawaban keliru yang lazim:** "Kedua if tidak mungkin sama-sama jalan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa keluaran program di bawah untuk `java Suhu 38` dan `java Suhu 37`?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-03/coba
  nano Suhu.java
  ```
  Isi berkasnya:
  ```
  public class Suhu {
      public static void main(String[] args) {
          int suhu = Integer.parseInt(args[0]);
          if (suhu >= 38) {
              System.out.println("demam");
          } else {
              System.out.println("normal");
          }
      }
  }
  ```
  ```
  javac Suhu.java
  java Suhu 38
  java Suhu 37
  ```
- **Hasil diharapkan:** `demam` lalu `normal`.
- **Gerbang 2:** Mentee menyebut nilai batasnya dan apa yang berubah bila `>=` diganti `>`.
