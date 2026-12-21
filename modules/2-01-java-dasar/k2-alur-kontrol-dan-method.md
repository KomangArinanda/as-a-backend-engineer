# K2. Alur kontrol dan method [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Program bergerak dari atas ke bawah, kecuali kamu mengubah
  alurnya. **Percabangan** (`if/else`, `switch`) memilih jalur berdasarkan
  kondisi. **Perulangan** (`for`, `while`, `for-each`) mengulang blok. **Method**
  membungkus langkah yang sering dipakai, menerima parameter, dan
  mengembalikan hasil. Dengan tiga hal ini kamu bisa menyusun hampir semua logika.
- **Mekanisme:** `if` mengevaluasi kondisi `boolean`. `switch` modern memakai
  panah `->` dan bisa dipakai sebagai ekspresi yang menghasilkan nilai
  (kasus yang tidak tertutup ditolak compiler kalau tidak ada `default`).
  `for (int i = 0; i < n; i++)` mengulang `n` kali. `for (T x : daftar)`
  mengulang tiap elemen tanpa indeks. Method punya **scope**: variabel yang
  dibuat di dalam hanya hidup di dalam. Parameter primitive disalin ke method,
  sedangkan objek yang dikirim berbagi alamat yang sama.
- **Analogi:** percabangan itu persimpangan jalan dengan rambu. Perulangan itu
  putaran di bundaran: tetap berputar sampai kondisi keluar terpenuhi. Method
  itu resep yang diberi nama: kamu cukup bilang namanya, tidak perlu menulis
  ulang langkahnya. Analogi ini berhenti di scope: resep tidak membawa
  bahan dari dapur lain.
- **Contoh konkret:** `kategori(stok)` mengembalikan `"HABIS"`, `"MENIPIS"`,
  atau `"AMAN"`. Satu method, satu tugas, dipanggil dari mana saja.
- **Salah kaprah umum:** (1) "Loop `<=` dan `<` sama saja." Salah satunya
  membuat error *off-by-one* di elemen terakhir. (2) "Kondisi `if` yang rumit
  itu tanda cerdas." Pecah jadi method bernama jelas. (3) "Mengubah parameter
  di dalam method mengubah variabel pemanggil." Untuk primitive tidak, untuk
  isi objek bisa.
- **Pendalaman:** [S] `break`/`continue`, dan loop berlabel. [S] *early return*
  untuk mengurangi `if` bersarang. [B] rekursi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah loop `for (int i = 0; i <= daftar.size(); i++)` selalu
  gagal di iterasi terakhir. Apa yang salah, dan bagaimana kamu
  menulisnya supaya masalah itu tidak mungkin terjadi?
- **Pertanyaan varian:** Method `kategori(int stok)` punya tiga cabang `if/else`
  di dalam satu method yang panjang 80 baris. Apa yang kamu ubah supaya
  mudah dibaca dan dites?
- **Kriteria tuntas:** Indeks valid hanya `0` sampai `size() - 1`. `<=` mencoba
  elemen ke-`size()` yang tidak ada (`IndexOutOfBoundsException`). Perbaikan:
  `<`, atau `for-each` yang tidak memakai indeks. Varian: pecah jadi method
  kecil dengan satu tugas dan nama yang menjelaskan, pakai *early return*,
  tes tiap method sendiri.
- **Jawaban keliru yang lazim:** "Tambah `try/catch` untuk menangkap error
  itu." (Itu menutupi, bukan memperbaiki.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method `kategori` dipanggil dengan stok
  `0, 5, 10, 250`. Apa hasil tiap panggilan? Lalu apa yang terjadi kalau loop
  memakai `i <= stok.size()`?
- **Perintah:**
  ```
  cd ~/labs/java-dasar
  cat > Kontrol.java <<'EOF'
  import java.util.List;

  public class Kontrol {
      static String kategori(int stok) {
          if (stok <= 0) return "HABIS";
          else if (stok < 10) return "MENIPIS";
          return "AMAN";
      }
      static String arti(String status) {
          return switch (status) {
              case "PAID", "SETTLED" -> "lunas";
              case "PENDING" -> "menunggu";
              default -> "tidak dikenal";
          };
      }
      public static void main(String[] args) {
          List<Integer> stok = List.of(0, 5, 10, 250);
          int total = 0;
          for (int s : stok) { System.out.println(s + " -> " + kategori(s)); total += s; }
          System.out.println("total=" + total + " | " + arti("PAID") + " | " + arti("X"));
          try {
              for (int i = 0; i <= stok.size(); i++) total += stok.get(i);
          } catch (IndexOutOfBoundsException e) { System.out.println("off-by-one: " + e.getMessage()); }
      }
  }
  EOF
  java Kontrol.java
  ```
- **Hasil diharapkan:** `0 -> HABIS`, `5 -> MENIPIS`, `10 -> AMAN`, `250 -> AMAN`,
  lalu `total=265 | lunas | tidak dikenal`, lalu
  `off-by-one: Index 4 out of bounds for length 4`.
- **Gerbang 2:** Kalau mentee memprediksi `10 -> MENIPIS`: tanya batas
  `< 10` dan `<= 0`: "angka 10 masuk cabang mana?" Untuk off-by-one: minta
  mentee menyebut indeks pertama dan terakhir yang valid untuk daftar 4 elemen.
