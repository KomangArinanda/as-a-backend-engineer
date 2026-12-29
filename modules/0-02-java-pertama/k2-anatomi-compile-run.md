# K2. Anatomi HelloWorld, Compile, dan Run [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Program Java ditulis di dalam class. Eksekusi dimulai dari method `main`. `System.out.println` menampilkan teks. Nama class `public` harus sama persis dengan nama berkas.
- **Mekanisme:** Baris demi baris: `// ...` komentar, diabaikan. `public class HelloWorld {` membuka class. `public static void main(String[] args) {` titik mulai yang dicari JVM. `System.out.println("Hello, World!");` satu statement, diakhiri `;`. Dua `}` menutup `main` lalu class. Huruf besar dan kecil dibedakan.
- **Analogi:** Class seperti map berlabel, `main` seperti halaman "mulai di sini". Analogi berhenti di sini: map tetap terbaca bila labelnya salah, Java menolaknya.
- **Contoh konkret:** `javac HelloWorld.java` (nama berkas, dengan akhiran), lalu `java HelloWorld` (nama class, tanpa akhiran).
- **Salah kaprah umum:** (1) "`java HelloWorld.class` juga benar." Salah, akhiran itu dianggap bagian nama. (2) "Menyimpan berkas sudah mengubah programnya." `.class` baru berubah setelah `javac` dijalankan lagi.
- **Pendalaman:** [S] Arti `public`, `static`, `void` dibahas di modul 0-03. [B] `nano` adalah editor di terminal: `Ctrl`+`O` lalu `Enter` menyimpan, `Ctrl`+`X` keluar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Apa keluaran dua baris ini, dan mengapa berbeda? `System.out.println("10 - 4");` dan `System.out.println(10 - 4);`
- **Pertanyaan varian:** Baris pertama diberi `//` di depannya, lalu program di-compile ulang dan dijalankan. Apa yang tampil?
- **Kriteria tuntas:** `10 - 4` lalu `6`; teks di antara kutip ditampilkan apa adanya, tanpa kutip dihitung dulu. Varian: hanya `6`, karena baris komentar diabaikan.
- **Jawaban keliru yang lazim:** "Keduanya menampilkan 6."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila `println` diganti `print` dan ada dua baris berurutan, bagaimana tampilannya?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-02/coba
  nano HelloWorld.java
  ```
  Di dalam `main`, ganti satu baris `println` dengan dua baris ini, simpan, lalu keluar:
  ```
  System.out.print("Halo ");
  System.out.print("Dunia");
  ```
  Lalu:
  ```
  javac HelloWorld.java
  java HelloWorld
  ```
- **Hasil diharapkan:** `Halo Dunia` pada satu baris; prompt berikutnya menempel di belakangnya karena `print` tidak berpindah baris. TODO(verify): tombol `nano` di macOS.
- **Gerbang 2:** Mentee menyebut perbedaan argumen `javac` (nama berkas) dan `java` (nama class).
