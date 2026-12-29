# Review hasil

Dijalankan dari `~/labs/dasar/0-05/tugas` sesudah tugas mandiri, selagi server mentee masih menyala.
Semua perintah **hanya membaca**: tidak ada yang meng-compile atau mengubah berkas.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `ServerKampus.class`, `ServerKampus.java`, `catatan.txt` |
| `.class` tidak usang | `find . -name ServerKampus.java -newer ServerKampus.class` | tidak ada keluaran |
| Halaman baru | `curl -s http://127.0.0.1:58105/jadwal` | jadwal buatan mentee |
| Berhasil | `curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:58105/jadwal` | `200` |
| Tidak ada | `curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:58105/tidak-ada` | `404` |
| Header | `curl -s -i http://127.0.0.1:58105/jadwal` | `200 OK` dan `Content-type: text/plain; charset=utf-8` |
| Port (Linux) | `ss -tln \| grep 58105` | satu baris `LISTEN` pada `127.0.0.1` |
| Port (macOS) | `lsof -nP -iTCP:58105 -sTCP:LISTEN` | satu baris `127.0.0.1:58105`. TODO(verify) |
| Catatan | `cat catatan.txt` | `200`, `404`, `405`, `500` beserta perintahnya |

Reviewer juga bertanya: siapa client dan server pada tiap perintah, apa arti `127.0.0.1` dan `58105`,
mengapa server harus dinyalakan ulang sesudah kode diubah, dan kelompok status mana untuk tiap angka.
