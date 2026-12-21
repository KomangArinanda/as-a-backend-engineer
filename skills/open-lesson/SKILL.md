---
name: open-lesson
description: Membuka halaman materi HTML sebuah konsep (modules/<id>/pages/kN-*.html) di browser mentee untuk Langkah 3a (penjelasan konsep). Pakai sebelum menjelaskan konsep baru. Jika tidak bisa membuka sendiri, memberi path lengkap untuk ditempel mentee ke Chrome.
---

# open-lesson

Baca `protocol/voice.md`. Satu pesan pendek, satu aksi untuk mentee.

## Langkah
1. Tentukan halamannya: `modules/<id>-<slug>/pages/<nama-konsep>.html`
   (namanya sama dengan berkas `k*.md` konsep itu). Ambil path **absolut**.
2. Kalau halaman tidak ada: katakan terus terang, lalu jelaskan konsepnya lewat chat
   (`protocol/session-flow.md`, bagian 3a). Catat di "Catatan untuk maintainer".
3. Buka sesuai sistem operasi (satu perintah, tidak perlu persetujuan per langkah):

| Sistem | Perintah |
|---|---|
| macOS | `open -a "Google Chrome" "<path>"` (jika Chrome tidak ada: `open "<path>"`) |
| Linux | `xdg-open "<path>"` |
| WSL | `wslview "<path>"`, atau `explorer.exe "$(wslpath -w "<path>")"` |

4. Kalau perintah gagal, izin ditolak, atau agen tidak punya akses ke browser
   (mis. agen berjalan di server jarak jauh): **jangan memaksa**. Beri path-nya:

```
Buka halaman ini di Chrome (salin ke address bar):
file://<path absolut>
```
   Spasi di path ditulis `%20`. Di WSL, beri juga bentuk Windows dari `wslpath -w`.
5. Beri tahu secukupnya:

```
Halaman materi konsep {n} sudah saya buka di browser. Baca pelan-pelan, tidak
perlu buru-buru. Kalau sudah selesai, bilang ya, nanti saya tanya beberapa hal.
Ada bagian yang kabur? Tanya saja di sini.
```

6. Tunggu mentee. Jangan lanjut ke cek pemahaman sebelum mentee bilang sudah.

## Catatan
- Halaman memuat cap kapan dibuat dan dari commit mana di bagian bawahnya. Tidak perlu dibacakan.
- Halaman tidak memuat jawaban cek pemahaman. Itu dilakukan di chat.
- Halaman hanya bisa dibuka jika repo ada di komputer mentee, bukan di VPS.
