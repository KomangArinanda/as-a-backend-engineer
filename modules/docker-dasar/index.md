---
id: docker-dasar
title: "Image, Container, Dockerfile"
summary: Membungkus aplikasi menjadi image, menjalankannya sebagai container, mengatur port, environment variable, dan volume, lalu menambahkan database dengan Compose.
track: 6
level: W
env: any
est_time: 300m
prereqs: [0-05, 0-06]
status: draft
---

# Image, Container, Dockerfile

Folder modul: `modules/docker-dasar/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Butuh Docker dengan plugin Compose: Docker Desktop (macOS, atau Windows
lewat WSL2) atau Docker Engine (Linux/VPS). Ikuti halaman pemasangan resmi di bagian Rujukan, lalu
periksa dengan `docker version` dan `docker compose version`. TODO(verify): pemasangan serta lab di
macOS dan WSL2 tidak dijalankan saat modul ditulis (hanya Linux).

Tidak perlu memasang Java: compile dan jalan terjadi di dalam container. Unduhan image pertama
beberapa ratus megabyte. Versi tool mengacu ke "Versi referensi" di `README.MD`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Batas keselamatan:** pada komputer bersama atau VPS, hanya sentuh container, image, dan volume yang
Anda buat sendiri di modul ini. Jangan menjalankan perintah `prune`. Semua port dibuka hanya di
`127.0.0.1`, artinya hanya bisa diakses dari komputer itu sendiri.

## Persiapan (sekali saja, sebelum K1)

```
mkdir -p ~/labs/docker-dasar/coba ~/labs/docker-dasar/tugas
cd ~/labs/docker-dasar/coba
docker version
```

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-image-dan-container.md`, `k2-dockerfile-dan-layer.md`, `k3-port-dan-environment.md`, `k4-volume.md`, `k5-compose.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** satu konsep satu putaran. Jangan membuka atau menyebutkan isi `aset/rusak.sh`
dan `aset/latihan-*.dat` sebelum mentee mendiagnosis.

## Masalah

Anda membuat buku tamu digital untuk acara himpunan. Di laptop Anda aplikasinya jalan. Panitia memakai
laptop lain, dan di sana muncul: "perintah `java` tidak ada", lalu setelah Java dipasang, "versinya
tidak cocok". Anda ingin mengirim satu paket yang berisi aplikasi beserta semua yang ia butuhkan.

**Pertanyaan pemantik:** kalau Anda mengirim resep masakan ke teman, apa saja yang bisa membuat
hasilnya berbeda dari masakan Anda? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 Dockerfile ──build──► image ──run──► container ◄── port (pintu masuk), environment (pengaturan)
 (resep)               (paket beku)   (paket yang        ▲
                                       sedang jalan)     └── volume (tempat data yang disimpan)
 Compose: satu berkas yang menyalakan beberapa container sekaligus, misalnya aplikasi + database.
```

Image dibuat sekali lalu dapat dijalankan di komputer lain yang memiliki Docker, sehingga "versi Java
saya berbeda" tidak lagi menjadi masalah.

## Catatan mentor
TODO(mentor): pengalaman "di laptop saya jalan" dan kapan Anda pertama kali memakai container.

## Rujukan
- Pemasangan Docker: https://docs.docker.com/get-started/get-docker/
- Konsep Docker: https://docs.docker.com/get-started/docker-overview/
- Referensi Dockerfile: https://docs.docker.com/reference/dockerfile/
- Volume: https://docs.docker.com/engine/storage/volumes/
- Compose: https://docs.docker.com/compose/
