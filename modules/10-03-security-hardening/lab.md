# Tugas mandiri: audit lalu perbaiki

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track10/10-03/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`, `mati`,
`pm` harus terdefinisi.

## Gambaran tugas
Aplikasi toko latihan sudah jalan, tetapi punya beberapa celah. **Audit** berarti
memeriksa satu per satu, mencatat temuan, memperbaiki, lalu membuktikan.
Anda hanya mengubah baris di sekitar komentar `ISI`. Skrip `bukti.sh` menguji
tiap perbaikan terhadap aplikasi Anda sendiri di `127.0.0.1`.

| ISI | Berkas (`src/main/java/lab/idp/toko/`) | Yang diperiksa |
|---|---|---|
| 1 | `AlamatController.java` | siapa boleh membaca alamat |
| 2 | `CariController.java` | teks pencarian |
| 3 | `ProfilController.java` | kolom yang dikirim |
| 4 | `src/main/resources/application.properties` | kunci admin |
| 5 | `Keamanan.java` | header keamanan |
| 6 | `Keamanan.java` | CORS |
| 7 | `Keamanan.java` | CSRF |
| 8 | `pom.xml` | pustaka bercelah |

## Bekal sebelum mengisi
Jelaskan dan pastikan mentee paham sebelum langkah 1.

| Keperluan | Potongan |
|---|---|
| Nama pengguna yang login | `siapa.getName()` |
| Query dengan nilai terpisah | `jdbc.queryForList("... = ? AND ... = ?", a, b)` |
| Mengandung teks tertentu | `barang LIKE ?` dengan nilai `"%" + kata + "%"` |
| Membaca variabel lingkungan | `lab.kunci-admin=${NAMA_VARIABEL}` |
| Menambah Content Security Policy | `.headers(h -> h.contentSecurityPolicy(p -> p.policyDirectives("...")))` |
| Daftar origin yang persis | `c.setAllowedOrigins(List.of("..."))` |
| Kebijakan CSP untuk API JSON | `default-src 'none'; frame-ancestors 'none'` |

CSRF di Spring Security **aktif sendiri** bila tidak dimatikan. `frame-ancestors
'none'` berarti halaman tidak boleh dibungkus di dalam halaman lain.

## Langkah
1. **Audit keadaan awal.** Belum mengubah apa pun:
   ```
   nyala
   bash bukti.sh | tee awal.txt
   ```
   Hampir semua baris `GAGAL`; beberapa baris `LULUS` karena fungsi normal memang
   sudah jalan. Untuk tiap `GAGAL`, tulis di `HASIL.md` apa risikonya.
2. **Perbaiki ISI 1, 2, 3.** Sesudah mengubah kode, jalankan `nyala` lagi.
3. **ISI 4: kunci admin.** Kunci lama sudah pernah tertulis di berkas, jadi buat
   yang baru dan simpan di `.env`:
   ```
   printf 'ADMIN_KEY=%s\n' "$(openssl rand -hex 16)" >> .env
   export ADMIN_KEY=$(grep '^ADMIN_KEY=' .env | cut -d= -f2-)
   ```
   Ubah baris `lab.kunci-admin` agar membaca variabel itu, lalu `nyala`.
4. **ISI 5, 6, 7** di `Keamanan.java`, lalu `nyala`.
5. **ISI 8.** `python3 pindai.py`, putuskan: naikkan versi atau buang. Cari
   dahulu apakah pustaka itu dipakai: `grep -r 'org.apache.commons' src`.
6. **Buktikan.** `nyala`, lalu `bash bukti.sh | tee akhir.txt`. Targetnya
   `SEMUA LULUS`.
7. **Tulis `HASIL.md`** dengan judul `## Temuan` (celah, risiko, perbaikan per
   nomor ISI), `## Bukti` (salin isi `akhir.txt`), dan `## Sisa risiko` (minimal
   dua hal yang belum dijaga aplikasi ini). Lalu `mati`.

## Petunjuk khusus modul
- Nomor 1: "Informasi apa yang sudah Anda punya tentang pemanggil, tetapi belum
  dipakai di query?"
- Nomor 2: "Bagian mana dari kalimat SQL yang berasal dari luar?"
- App gagal start sesudah ISI 4: "Variabel apa yang diminta `app.log`?"
- Nomor 7: "Baris mana yang mematikan sesuatu yang bawaannya menyala?"
- Status `500`: "Apa kata `app.log` di baris yang menyebut `Exception`?"
