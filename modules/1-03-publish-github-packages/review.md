# Review hasil

Dijalankan di lab. Semua perintah hanya membaca. **Jangan mencetak token.**

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| distributionManagement ada | `grep -A3 distributionManagement ~/labs/greeting-lib/pom.xml` | `id` dan `url` ke `maven.pkg.github.com/<owner>/greeting-lib` |
| Owner huruf kecil | `grep maven.pkg.github.com ~/labs/greeting-lib/pom.xml` | Owner semua huruf kecil |
| Token tidak di project | `grep -rn "ghp_\|github_pat_" ~/labs \|\| echo bersih` | `bersih` |
| settings.xml merujuk env | `grep -c '${env.GITHUB_TOKEN}' ~/.m2/settings.xml` | `1` atau lebih |
| Izin settings.xml | `stat -f %Lp ~/.m2/settings.xml` (macOS) atau `stat -c %a ~/.m2/settings.xml` | `600` |
| Paket terbit | Mentee menunjukkan tab Packages di GitHub | Versi `1.1.1` terlihat |
| Diunduh dari remote | `find ~/.m2/repository/id/lab/greeting-lib -name '*1.1.1.jar'` | Satu jar, muncul setelah salinan lokal dihapus |
| Catatan ditulis | `wc -l ~/labs/greeting-lib/NOTES.md` | Sekitar 5 baris atau lebih |
