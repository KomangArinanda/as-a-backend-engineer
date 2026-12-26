# K4. Interface dan polimorfisme [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Interface** adalah kontrak: daftar method yang harus dimiliki
  sebuah class, tanpa isi. Class yang `implements` interface wajib mengisi
  semua method itu. **Polimorfisme** berarti kode memakai kontrak, bukan
  class konkritnya, jadi berbagai class bisa dipakai lewat cara yang sama.
  Ini cara membuat banyak aturan bisa ditambah tanpa mengubah kode yang
  memakainya.
- **Mekanisme:** Variabel bertipe interface (`Aturan a`) boleh menunjuk objek
  class mana pun yang mengimplementasikannya. Saat `a.periksa(p)` dipanggil,
  JVM memilih implementasi sesuai objek aslinya saat program berjalan.
  `List<Aturan>` bisa berisi campuran class. Satu class bisa
  mengimplementasikan banyak interface, tetapi hanya mewarisi satu class.
  Pilih **komposisi** (menyimpan objek lain) daripada pewarisan kalau kamu
  hanya ingin memakai perilaku, bukan menjadi turunannya.
- **Analogi:** colokan listrik. Alat apa pun yang colokannya cocok bisa
  dipasang ke stopkontak yang sama. Stopkontak tidak peduli itu kipas atau
  lampu. Analogi ini berhenti di kontrak: colokan tidak menjamin alat itu
  bekerja dengan benar, hanya bahwa ia cocok.
- **Contoh konkret:** `interface Aturan { void periksa(Produk p); }` dengan
  `HargaPositif` dan `StokTidakNegatif`. Menambah aturan baru berarti menulis
  satu class baru. Kode impor yang memanggil `for (Aturan a : aturan)` tidak
  berubah.
- **Salah kaprah umum:** (1) "Interface itu hanya formalitas." Ia yang membuat
  kode bisa dites dan diganti. (2) "Satu interface per class itu wajib."
  Satu interface baru berguna kalau ada minimal dua implementasi atau kebutuhan
  tes. (3) "Pewarisan lebih baik daripada interface untuk berbagi kode."
  Pewarisan mengikat erat. Komposisi lebih longgar.
- **Pendalaman:** [S] method `default` di interface. [S] lambda sebagai
  implementasi interface dengan satu method. [B] class abstrak vs interface.

## Fakta tambahan (dipakai halaman materi)
- Class yang `implements` tanpa mengisi method ditolak compiler.
- Compiler memeriksa tipe variabel; JVM memilih method dari objek aslinya.
- Method `default` memberi isi bawaan; interface satu method bisa diisi lambda.
- Jangan beri nilai bawaan yang terlihat sah untuk jenis yang tidak dikenal
  (studi kasus: ongkir 0 untuk kurir baru).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Method `checkout` membuat `new Email()` di dalamnya lalu
  mengirim struk. Kamu mau mengetes `checkout` tanpa mengirim email sungguhan.
  Apa yang kamu ubah, dan bagaimana interface membantu?
- **Pertanyaan varian:** `class Antrean extends ArrayList<String>` menimpa `add`
  supaya teks kosong ditolak. Teks kosong tetap bisa masuk. Kenapa, dan bentuk
  apa yang lebih aman?
- **Kriteria tuntas:** `checkout` menerima `Notifikasi` dari luar (parameter atau
  constructor), tidak membuatnya sendiri; tes memberi implementasi palsu yang
  mencatat pesannya. Varian: pewarisan membawa semua method induk (`addAll`,
  `add(index, x)`, dll.) yang melewati pemeriksaan. Perbaikan: komposisi, simpan
  list `private` dan buka hanya method yang perlu.
- **Jawaban keliru yang lazim:** "Tambah `if (sedangTes)`." "Timpa saja semua
  method satu per satu tanpa sadar ada yang terlewat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua class `Ppn` dan `BebasPajak`
  mengimplementasikan `Pajak`. Program memanggil `hitung(100000)` lewat
  `List<Pajak>`. Apa keluarannya, dan siapa yang memilih class mana yang dipanggil?
- **Perintah:**
  ```
  cd ~/labs/java-dasar
  cat > Antarmuka.java <<'EOF'
  import java.math.BigDecimal;
  import java.util.List;

  public class Antarmuka {
      interface Pajak { BigDecimal hitung(BigDecimal harga); }
      static class Ppn implements Pajak {
          public BigDecimal hitung(BigDecimal h) { return h.multiply(new BigDecimal("0.11")); }
      }
      static class BebasPajak implements Pajak {
          public BigDecimal hitung(BigDecimal h) { return BigDecimal.ZERO; }
      }
      public static void main(String[] args) {
          List<Pajak> aturan = List.of(new Ppn(), new BebasPajak());
          BigDecimal harga = new BigDecimal("100000");
          for (Pajak p : aturan) System.out.println(p.getClass().getSimpleName() + " -> " + p.hitung(harga));
      }
  }
  EOF
  java Antarmuka.java
  ```
- **Hasil diharapkan:** `Ppn -> 11000.00` dan `BebasPajak -> 0`.
- **Gerbang 2:** Kalau mentee tidak yakin siapa yang memilih: tunjukkan bahwa
  tipe variabel `p` adalah `Pajak`, tetapi JVM melihat objek aslinya saat jalan.
  Minta mentee menambahkan class ketiga tanpa menyentuh loop.
