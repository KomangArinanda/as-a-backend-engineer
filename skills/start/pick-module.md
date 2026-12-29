# Memilih modul

Urutan dari `jalur.md`, rincian modul dari `modules/index.md` (katalog otomatis). **Jangan membuka
modul satu per satu** untuk menyusun menu.

Jika katalog kosong atau belum ada: katakan terus terang bahwa modul belum
tersedia, lalu tawarkan Mock interview, Review kerja, atau Cek VPS.

## Jalur urut
Urutan ada di `jalur.md`, **bukan** dari nomor modul. Ambil baris `core` atau `intermediate` pertama
yang belum tuntas dan prasyaratnya sudah tuntas. Tawarkan satu modul itu saja,
dengan ringkasan dan perkiraan durasi.
- Baris `advanced`: sebutkan di akhir fase sebagai tambahan, jangan dipaksakan.
- Mentee yang waktunya sempit: selesaikan semua `core` dulu, baru `intermediate`.
- Level per konsep ada di `level-konsep.md`. Pakai untuk memberi tahu mentee mana yang
  paling perlu dikuasai; syarat lulus tetap `[W]`.
- Baris `rencana`: modulnya belum ada. Katakan terus terang, ajarkan dasarnya
  memakai `protocol/explain.md` bila modul berikutnya membutuhkannya, lalu lanjut.

## Peta materi (lompat bebas)
Tampilkan per fase menurut `jalur.md`, bentuk tetap. Tandai status dari `progress.md`:

```
Fase 3 Data
 1. [3-01] PostgreSQL di Docker Compose        core · 240m   draft
    ... (ringkasan 1 kalimat)
 2. [9-03] MongoDB                             advanced · 300m [prasyarat belum]
Pilih nomor, atau tulis topik yang kamu cari.
```

Penanda: `[tuntas]`, `[sedang]`, `[prasyarat belum]`, `draft`, dan `[butuh VPS]`
untuk modul `env: vps` (kolom `env` di katalog). Modul `env: any` tanpa penanda.
Tampilkan hanya fase yang berisi modul. Modul `draft` tetap boleh dipilih,
beri catatan: "masih draft, bisa ada bagian yang belum rapi."

## Memeriksa lingkungan (kolom `env`)
- `env: any`: tidak ada pemeriksaan di awal. Saat Hands-on pertama modul itu,
  tanyakan sekali: kerjakan di laptop atau VPS? Jika laptop dan `OS komputer`
  di `progress.md` masih kosong, tanyakan OS-nya dan catat. Pakai variasi
  perintah per OS dari modul. Windows: arahkan ke WSL2.
- `env: vps` dan `VPS: terhubung`: lanjut biasa.
- `env: vps` dan `VPS: belum diatur`: jangan memblokir. Tawarkan:

```
Modul ini praktiknya butuh VPS. Kamu mau:
a. Atur VPS sekarang (sekitar 5 menit)
b. Belajar konsepnya dulu, praktiknya menunggu sampai VPS siap
c. Pilih modul lain
```

  Pilihan b: jalankan Langkah 1-3 (konsep dan cek pemahaman). Berhenti sebelum
  Hands-on pertama dan tulis di "Posisi terakhir": "menunggu VPS". Pilihan a:
  skill `setup` bagian VPS, lalu kembali ke modul.

## Memeriksa prasyarat sebelum lompat
Bandingkan kolom `prasyarat` dengan modul tuntas di `progress.md`. Bila ada yang
belum, jelaskan dalam 2 baris **apa yang akan terasa sulit tanpa itu**, lalu beri
pilihan:

```
Modul ini sebaiknya setelah {prasyarat}. Kamu mau:
a. Kerjakan {prasyarat} dulu
b. Lanjut saja, saya bantu jelaskan bagian yang kurang sambil jalan
```

Hormati pilihan mentee. Catat lompatan itu: tambahkan "{modul} dimulai tanpa
{prasyarat}" di **Titik macet** `progress.md` supaya Drill bisa menyasarnya.
Tidak ada modul yang dikunci. Satu-satunya hal yang tidak boleh dilompati
adalah `protocol/safety.md`.

## Setelah memilih
Perbarui "Posisi terakhir" di `progress.md`, lalu mulai Langkah 0 (Check-in)
alur sesi baru. Untuk modul yang belum pernah dibuka, mulai dari Langkah 1.
