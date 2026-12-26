# K3. Optional: nilai yang mungkin tidak ada [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Optional** adalah kotak yang berisi satu nilai atau kosong. Ia
  dipakai sebagai **tipe kembalian** untuk menyatakan "hasil ini mungkin tidak
  ada", sehingga pemanggil dipaksa memikirkannya. Ini menggantikan `null` yang
  diam-diam menunggu meledak jadi `NullPointerException`.
- **Mekanisme:** Buat dengan `Optional.of(x)` (x tidak boleh `null`),
  `Optional.ofNullable(x)` (boleh `null`), atau `Optional.empty()`. Baca
  dengan: `map(...)` (ubah isi bila ada), `orElse(default)` (nilai pengganti),
  `orElseThrow(...)` (lempar exception pilihanmu bila kosong), `ifPresent(...)`
  (kerjakan bila ada). `get()` tanpa cek melempar `NoSuchElementException`,
  hindari. `stream.findFirst()` dan `max()` mengembalikan Optional.
- **Analogi:** kotak paket yang bisa kosong. Kamu wajib membuka dan melihat isi
  sebelum memakainya, bukan menebak. Analogi ini berhenti di `get()`: `get()`
  membuka kotak tanpa melihat dan langsung meledak kalau kosong.
- **Contoh konkret:** `cariPelanggan(id)` mengembalikan
  `Optional<Pelanggan>`. Pemanggil menulis `.orElseThrow(() -> new
  PelangganTidakAda(id))`. Satu baris menjelaskan apa yang terjadi bila
  tidak ketemu.
- **Salah kaprah umum:** (1) "`Optional.get()` aman karena tipenya Optional."
  Sama berbahayanya dengan `null` kalau tidak dicek. (2) "Pakai Optional untuk
  semua field dan parameter." Ia untuk tipe kembalian. (3) "`orElse(f())`
  hanya memanggil `f()` bila kosong." `f()` selalu dipanggil. Pakai `orElseGet`.
  (4) "Optional menggantikan penanganan error." Ia hanya membuat "tidak ada"
  eksplisit.
- **Tambahan di halaman:** `Optional.of(null)` langsung melempar
  `NullPointerException`. `map` pada kotak kosong tidak menjalankan fungsinya.
  Studi kasus: `orElse(daftarkan(email))` membuat akun baru di tiap login;
  argumen `orElse` tidak boleh punya efek samping.
- **Pendalaman:** [S] `flatMap`, `filter`, `or`. [S] `Optional` vs exception
  untuk kasus "tidak ditemukan" (Track 1). [B] `OptionalInt` untuk primitive.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `cariProfil(id)` mengembalikan `Optional<Profil>`, dan
  `Profil::telepon` bisa mengembalikan `null`. Tulis satu rantai yang memberi
  `"-"` kalau profil tidak ada **atau** teleponnya kosong. Kenapa rantai itu
  tidak meledak?
- **Pertanyaan varian:** Ubah `if (o.isPresent()) return o.get().email(); else
  return "-";` tanpa `isPresent` dan `get`. Apa untungnya?
- **Kriteria tuntas:** `cariProfil(id).map(Profil::telepon).orElse("-")`. Kalau
  fungsi di `map` mengembalikan `null`, hasilnya Optional kosong, jadi kedua
  keadaan jatuh ke `orElse`. Varian: `o.map(P::email).orElse("-")`; satu
  ekspresi, tidak ada jalan untuk memanggil `get` tanpa cek.
- **Jawaban keliru yang lazim:** "Perlu `if (telepon != null)` di dalam
  `ifPresent`." "`map` melempar `NullPointerException` kalau hasilnya `null`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method `cari(9)` mengembalikan Optional
  kosong. Apa keluaran `map(...).orElse(...)`, `ifPresent`, `get()`, dan
  `orElseThrow` pada Optional itu?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Pilihan.java <<'EOF'
  import java.util.*;

  public class Pilihan {
      static final Map<Integer, String> NAMA = Map.of(1, "Ani", 2, "Budi");
      static Optional<String> cari(int id) { return Optional.ofNullable(NAMA.get(id)); }

      public static void main(String[] args) {
          System.out.println(cari(1).map(String::toUpperCase).orElse("?"));
          System.out.println(cari(9).map(String::toUpperCase).orElse("tidak ditemukan"));
          cari(2).ifPresent(n -> System.out.println("ada: " + n));
          try { cari(9).get(); } catch (NoSuchElementException e) { System.out.println("get() kosong: " + e.getMessage()); }
          try { cari(9).orElseThrow(() -> new IllegalArgumentException("pelanggan 9 tidak ada")); }
          catch (IllegalArgumentException e) { System.out.println("orElseThrow: " + e.getMessage()); }
      }
  }
  EOF
  java Pilihan.java
  ```
- **Hasil diharapkan:** `ANI`, `tidak ditemukan`, `ada: Budi`,
  `get() kosong: No value present`, `orElseThrow: pelanggan 9 tidak ada`.
- **Gerbang 2:** Kalau mentee menganggap `get()` aman: minta mentee menjelaskan
  bedanya dengan `NullPointerException`. Intinya: sama-sama meledak, tetapi
  Optional memberi tempat untuk memutuskan lebih awal.
