# K7. Anotasi, reflection, dan proxy: cara framework "membaca" kodemu [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di Spring Boot kamu menulis `@RestController`, `@Service`,
  `@Transactional`, lalu semuanya jalan tanpa kamu memanggil apa pun. Itu bukan
  sihir. **Anotasi** hanya label (metadata) di class, method, atau field.
  **Reflection** adalah cara program membaca class dan method saat jalan, lalu
  memanggilnya. **Proxy** adalah objek pembungkus yang menyela pemanggilan
  method untuk menambah kerja di sekitarnya. Framework membaca labelmu lewat
  reflection, lalu sering membungkus objekmu dengan proxy.
- **Mekanisme:** Anotasi sendiri tidak melakukan apa-apa. Ia dideklarasikan
  dengan `@interface`. `@Retention(RetentionPolicy.RUNTIME)` menjaga label tetap
  ada saat program jalan (bawaannya `CLASS`, jadi tidak terbaca reflection).
  `@Target` membatasi tempat pemakaiannya. Reflection: `Class`, `Method`, dan
  `Field` bisa didaftar (`getDeclaredMethods()`), dicek labelnya
  (`isAnnotationPresent`), dan dipanggil (`method.invoke(objek)`). Proxy dari
  `java.lang.reflect.Proxy` membuat objek yang mengimplementasikan interface,
  dan setiap pemanggilan masuk ke satu `InvocationHandler`: di situ framework
  menaruh "mulai transaksi", memanggil objek asli, lalu "commit" atau
  "rollback". Spring memakai ide yang sama, dengan alat lain bila tidak ada
  interface. TODO(verify): rincian pembuatan proxy di versi Spring yang dipakai
  di Track 1.
- **Analogi:** Anotasi itu stiker "rapuh" di kardus. Stiker tidak menjaga
  barang. Petugas gudang (framework) yang membaca stiker lalu memperlakukan
  kardus dengan hati-hati. Proxy itu resepsionis: tamu bertemu resepsionis
  dulu, baru diteruskan ke orang yang dituju. Analogi ini berhenti di satu
  titik: kalau orang di dalam memanggil rekannya langsung lewat telepon
  internal, resepsionis tidak tahu.
- **Contoh konkret:** `@Transactional` pada `simpan()`. Proxy membuka
  transaksi, memanggil `simpan()` asli, lalu commit. Kalau `simpan()` melempar
  exception, proxy rollback. Kalau `lapor()` di class yang sama memanggil
  `simpan()` lewat `this`, pemanggilan itu tidak melewati proxy, jadi transaksi
  tidak dibuka (**self-invocation**).
- **Salah kaprah umum:** (1) "Anotasi menjalankan sesuatu sendiri." Tanpa kode
  yang membacanya, stiker diam saja. (2) "Anotasi selalu terbaca saat jalan."
  Tanpa `RUNTIME` ia hilang. (3) "Reflection itu cepat dan aman dipakai di
  mana saja." Ia melewati pengecekan tipe saat kompilasi, jadi salah nama baru
  ketahuan saat jalan. (4) "`@Transactional` bekerja pada semua pemanggilan."
  Hanya yang melewati proxy.
- **Tambahan di halaman:** Handler proxy menerima `Method` milik interface.
  Label yang ditempel di class tidak terbaca lewat objek itu (studi kasus
  audit); ambil padanannya dengan `asli.getClass().getMethod(...)`.
- **Pendalaman:** [S] membuat anotasi dengan beberapa atribut dan nilai bawaan.
  [S] `Field.setAccessible` dan kenapa framework bisa mengisi field `private`.
  [B] anotasi di waktu kompilasi (annotation processor, mis. Lombok) dan
  bedanya dengan reflection saat jalan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu membuat proxy pencatat waktu seperti `ProxyDemo`. Rekanmu
  menaruh labelnya di method `private hitung()` dan menunggu catatannya muncul.
  Bisakah? Jelaskan dari cara proxy bekerja.
- **Pertanyaan varian:** Di `ProxyDemo`, apa yang dialami pemanggil kalau bagian
  `catch` mencetak `ROLLBACK` tetapi tidak melempar ulang penyebabnya?
- **Kriteria tuntas:** Tidak bisa. Proxy hanya menyela method interface yang
  dipanggil lewat proxy. Method `private` tidak ada di interface dan hanya
  dipanggil dari dalam objek asli. Pindahkan ke method publik di objek lain
  yang dibungkus. Varian: pemanggil mengira berhasil (handler mengembalikan
  `null`), jadi kegagalan tertelan.
- **Jawaban keliru yang lazim:** "Bisa, asal `RUNTIME`." "Reflection bisa
  membaca `private`, jadi proxy otomatis menyelanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program pertama mendaftar method dan
  hanya memanggil yang berlabel `@Jalankan`. Method mana yang tercetak? Lalu
  apa yang terjadi kalau baris `@Retention(RUNTIME)` dihapus? Pada program
  kedua, `lapor()` memanggil `simpan()` di dalamnya. Berapa kali "BEGIN"
  tercetak untuk `p.lapor()`?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Anotasi.java <<'EOF'
  import java.lang.annotation.*;
  import java.lang.reflect.Method;
  import java.util.Arrays;
  import java.util.Comparator;

  public class Anotasi {
      @Retention(RetentionPolicy.RUNTIME)
      @Target(ElementType.METHOD)
      @interface Jalankan { String nama(); }

      static class Tugas {
          @Jalankan(nama = "pertama") public void halo() { System.out.println("isi halo()"); }
          @Jalankan(nama = "kedua") public void salam() { System.out.println("isi salam()"); }
          public void diam() { System.out.println("tidak akan dipanggil"); }
      }

      public static void main(String[] args) throws Exception {
          Object tugas = Tugas.class.getDeclaredConstructor().newInstance();
          Method[] daftar = Tugas.class.getDeclaredMethods();
          Arrays.sort(daftar, Comparator.comparing(Method::getName));
          for (Method m : daftar) {
              if (m.isAnnotationPresent(Jalankan.class)) {
                  System.out.println("jalankan " + m.getAnnotation(Jalankan.class).nama());
                  m.invoke(tugas);
              }
          }
      }
  }
  EOF
  java Anotasi.java
  cat > ProxyDemo.java <<'EOF'
  import java.lang.reflect.InvocationTargetException;
  import java.lang.reflect.Proxy;

  public class ProxyDemo {
      public interface Layanan { void simpan(); void lapor(); }

      static class Asli implements Layanan {
          public void simpan() { System.out.println("  simpan data"); }
          public void lapor() { System.out.println("  lapor"); simpan(); }
      }

      public static void main(String[] args) {
          Layanan asli = new Asli();
          Layanan p = (Layanan) Proxy.newProxyInstance(
              Layanan.class.getClassLoader(), new Class<?>[] {Layanan.class},
              (proxy, m, a) -> {
                  System.out.println("BEGIN " + m.getName());
                  try {
                      Object hasil = m.invoke(asli, a);
                      System.out.println("COMMIT");
                      return hasil;
                  } catch (InvocationTargetException e) {
                      System.out.println("ROLLBACK");
                      throw e.getCause();
                  }
              });
          p.simpan();
          p.lapor();
      }
  }
  EOF
  java ProxyDemo.java
  ```
  Lalu hapus baris `@Retention(RetentionPolicy.RUNTIME)` di `Anotasi.java`,
  jalankan lagi, dan kembalikan.
- **Hasil diharapkan:** `Anotasi`: `jalankan pertama`, `isi halo()`, `jalankan
  kedua`, `isi salam()` (method `diam` tidak muncul). Tanpa `@Retention`: tidak
  ada keluaran. `ProxyDemo`: `BEGIN simpan`, `simpan data`, `COMMIT`, lalu
  `BEGIN lapor`, `lapor`, `simpan data`, `COMMIT`. Hanya satu `BEGIN` untuk
  `lapor`, karena panggilan `simpan()` di dalamnya tidak lewat proxy.
- **Gerbang 2:** Kalau mentee heran kenapa `BEGIN simpan` tidak muncul dua kali
  di `p.lapor()`: minta ia menunjuk siapa yang memanggil `simpan()` (objek
  `asli`, bukan `p`). Kaitkan ke `@Transactional` yang "tidak jalan".
