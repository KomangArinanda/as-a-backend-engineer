# Review hasil

Dijalankan pada folder `~/labs/catalog-service` (laptop atau VPS). Semua perintah hanya membaca.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Wrapper berfungsi | `./mvnw -v` | Baris `Apache Maven …` dan `Java version: …`; versi Java sesuai README |
| Executable jar ada | `ls -lh target/catalog-service-*.jar*` | Satu jar besar (puluhan MB) dan satu `.jar.original` yang jauh lebih kecil. TODO(verify) |
| Jar berisi dependency | `unzip -l target/catalog-service-*-SNAPSHOT.jar \| grep -c 'BOOT-INF/lib/'` | Angka lebih dari 20. TODO(verify) |
| Starter baru tanpa versi | `grep -B2 -A3 -i 'validation' pom.xml` | Blok dependency tanpa tag `<version>` |
| Versi dikelola parent | `./mvnw dependency:tree \| grep -i validation` | Ada baris starter validasi dengan versi terisi dan scope `compile` |
| Service sehat | `curl -s localhost:8080/actuator/health` | `{"status":"UP"}` saat aplikasi berjalan. TODO(verify) |
| Hanya localhost | Linux: `ss -tln \| grep 8080`. macOS: `lsof -nP -iTCP:8080 -sTCP:LISTEN` | Alamat `127.0.0.1:8080`, bukan `0.0.0.0` atau `*:8080`. TODO(verify) |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |
