# Review hasil

Dijalankan di folder lab (laptop atau VPS). Semua perintah hanya membaca.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Library jar biasa | `unzip -l ~/labs/greeting-lib/target/greeting-lib-1.1.0.jar \| grep Greeter` | `id/lab/greeting/Greeter.class` di akar jar, bukan di `BOOT-INF/classes`. TODO(verify) |
| Tanpa plugin Boot | `grep -c spring-boot ~/labs/greeting-lib/pom.xml` | `0` |
| Terpasang ke repository lokal | `find ~/.m2/repository/id/lab/greeting-lib/1.1.0 -name '*.jar'` | Satu berkas `greeting-lib-1.1.0.jar` |
| Konsumen memakai 1.1.0 | `cd ~/labs/catalog-service && ./mvnw dependency:tree \| grep greeting-lib` | Baris `id.lab:greeting-lib:jar:1.1.0:compile` |
| Ikut dikemas | `unzip -l ~/labs/catalog-service/target/catalog-service-*.jar \| grep greeting-lib` | Entri `BOOT-INF/lib/greeting-lib-1.1.0.jar`. TODO(verify) |
| Method baru ada | `unzip -p ~/.m2/repository/id/lab/greeting-lib/1.1.0/greeting-lib-1.1.0.jar id/lab/greeting/Greeter.class \| strings \| grep -c farewell` | Angka 1 atau lebih |
| Catatan ditulis | `wc -l ~/labs/greeting-lib/NOTES.md` | Sekitar 5 baris atau lebih |
