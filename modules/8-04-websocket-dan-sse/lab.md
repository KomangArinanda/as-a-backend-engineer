# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-04`
(Persiapan dan fungsi bantu di `index.md`).

## Hasil akhir
Layar pelanggan menerima status pesanan begitu berubah (SSE), dan ada ruang chat kecil (WebSocket).
Keduanya bekerja lewat Nginx.

## Yang sudah disediakan (baca dulu, jangan diubah)
| Kode | Kegunaan |
|---|---|
| `store.amati(k -> ...)` | menjalankan kode Anda setiap ada status baru |
| `store.terakhir(id)` | status terbaru satu pesanan, bisa kosong (`Optional`) |
| `store.sesudah(id, nomor)` | daftar status dengan nomor lebih besar dari `nomor` |
| `k.pesanan()`, `k.id()`, `k.status()` | isi satu kabar status |
| `penyiar.siarkan("chat", teks)` | mengumumkan teks ke saluran `chat` |
| `penyiar.dengarkan("chat", teks -> ...)` | menjalankan kode Anda untuk tiap teks di saluran itu |

`store` bertipe `PesananStore` dan `penyiar` bertipe `Penyiar`. Minta keduanya lewat constructor class Anda;
Spring yang mengisinya.

## Langkah
1. **Lihat keadaan awal.** Semua baris masih gagal, dan itu wajar.
  ```
  klien uji | tee sebelum.txt
  ```
2. **SSE.** Buat `src/main/java/lab/idp/toko/AlirController.java` untuk `GET /api/pesanan/{id}/alir`:
   - kembalikan `SseEmitter` dan catat per nomor pesanan;
   - kirim tiap status baru sebagai kejadian `status` yang punya `id`;
   - saat tersambung, kirim status terbaru; bila ada `Last-Event-ID`, kirim yang sesudah nomor itu;
   - kirim baris komentar paling lama tiap 4 detik (`@Scheduled`);
   - buang emitter yang selesai, habis waktu, atau gagal.

   Coba: `pasang`, lalu di satu terminal `klien pantau $D/api/pesanan/1/alir 30`, di terminal lain
   `curl -X POST "$D/api/pesanan/1/status?s=DIKIRIM"`.
3. **Chat.** Buat `ChatConfig.java`: alamat `/ws/chat`; pesan dari satu client diteruskan ke semua lewat
   `penyiar`; kirim ping paling lama tiap 4 detik; buang sesi yang tertutup.
4. **Nginx.** Ubah `nginx/conf.d/toko.conf` lalu `muat`. Kabar SSE harus langsung tiba, chat harus tersambung,
   dan halaman asing harus ditolak. Biarkan `proxy_read_timeout 15s`.
5. **Buktikan.**
  ```
  klien uji | tee sesudah.txt
  ```
  Pemeriksaan ini menunggu 20 detik dengan sengaja.
6. **`LAPORAN.md`** (kata sendiri), tiga bagian: `## SSE`, `## WebSocket`, `## Nginx`. Tulis apa yang Anda
   lakukan dan mengapa.

`sesudah.txt` harus sama persis dengan ini:

```text
sse        tipe=ok segera=ya
resume     ulang=ya
heartbeat  sse=ya ws=ya
diam       sse=terbuka ws=terbuka
chat       siaran=ya
origin     sendiri=diterima asing=ditolak
```

## Petunjuk khusus modul
- `tipe=salah`: "Apa yang dijawab server untuk alamat itu? Coba `curl -i`."
- `resume ulang=tidak`: "Header apa yang dikirim client saat menyambung lagi?"
- `ws=tidak`: "Coba pembukaan sambungan seperti di K3. Status berapa yang datang?"
- `sendiri=ditolak`: "Server membandingkan `Origin` dengan `Host`. Apa isi `Host` yang diteruskan Nginx?"
