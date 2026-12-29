# Review hasil

Dijalankan dari `~/labs/docker-dasar/tugas` sesudah tugas mandiri. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Dockerfile terisi | `grep -c '^[^#]*____' Dockerfile compose.yaml` | `Dockerfile:0` dan `compose.yaml:0` |
| Image ada | `docker image ls buku-tamu` | satu baris bertag `1` |
| Compile saat build | `docker image history buku-tamu:1` | ada baris `RUN` berisi `javac` |
| Container dan port | `docker ps --filter name=buku-tamu` | status `Up`, `127.0.0.1:8610->8080/tcp` |
| Batas memori | `docker inspect buku-tamu --format '{{.HostConfig.Memory}}'` | `268435456` |
| Environment | `curl http://127.0.0.1:8610/` | `Halo dari` diikuti nama mentee |
| Log | `docker logs buku-tamu` | baris `mendengarkan di 0.0.0.0:8080` |
| Compose jalan | `docker compose ps` | `app` dan `db` berstatus `Up`, `db` tanpa port komputer |
| Data di Redis | `curl http://127.0.0.1:8611/catatan` | catatan mentee |
| Volume | `docker volume ls --filter name=idp-lab-docker-dasar` | `idp-lab-docker-dasar_data-redis` (akhiran mengikuti pilihan mentee) |
| Penjelasan | `cat catatan.md` | membedakan isi image, pengaturan saat run, dan lokasi data |

Reviewer juga bertanya: mengapa `javac` ada di `RUN` dan `java` di `CMD`, dan apa yang hilang bila volume
`db` dibuang dari `compose.yaml`.
