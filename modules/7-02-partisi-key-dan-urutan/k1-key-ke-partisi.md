# K1. Dari key ke partisi: murmur2 dan buktinya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Producer memilih partisi dengan rumus tetap: `toPositive(murmur2(bytes key)) % jumlahPartisi`.
  Key yang sama dan jumlah partisi yang sama selalu memberi partisi yang sama, di mesin mana pun
  yang memakai producer Java dengan partitioner bawaan. Key **bukan ID unik**: ia label
  pengelompokan. Record dengan key `null` (tanpa key) tidak memakai rumus ini (K2).
- **Mekanisme:** `murmur2` adalah fungsi hash 32 bit. Hasilnya bisa negatif, jadi `toPositive`
  membuang bit tandanya (`& 0x7fffffff`) sebelum `%`. Yang di-hash adalah **byte** hasil
  serialisasi key, bukan objeknya. `"o1"` sebagai String dan `1` sebagai Integer menghasilkan byte
  berbeda, jadi partisinya bisa beda. Perhitungan ada di **producer**, bukan di broker: broker
  hanya menerima record dengan nomor partisi yang sudah ditentukan. Karena itu hitungan bisa
  diverifikasi dari luar: aplikasi lab punya endpoint `/partisi` yang memanggil `Utils.murmur2`
  dari `kafka-clients`, dan hasilnya harus sama dengan partisi nyata di broker.
  Key `""` (String kosong) bukan `null`: ia tetap di-hash dan masuk satu partisi tetap.
  Satu spasi di depan (`" o2"`), huruf besar, atau tanda kutip mengubah byte, jadi hash dan
  partisinya berubah. Uji nyata: dengan 3 partisi, `o1` dan `o3` tetap di partisi yang sama bila
  diberi spasi di depan, sedangkan `o2`, `o4`, `o5`, `o6` pindah. Peluang kebetulan sama = 1 per
  jumlah partisi, jadi tes dengan beberapa key bisa lulus palsu.
- **Analogi:** Kode pos pada surat: dua surat dengan kode pos sama selalu lewat kantor pos yang
  sama. Analogi ini berhenti di satu titik: kalau jumlah kantor pos bertambah, kode pos yang sama
  bisa dilayani kantor lain (K3).
- **Contoh konkret:** Hands-on: enam key `o1..o6` pada topik 3 partisi. Partisi nyata di broker
  sama dengan hitungan `/partisi`, dan `o2` serta `o3` kebetulan satu partisi.
- **Salah kaprah umum:** (1) "Key berbeda pasti partisi berbeda." Dua key bisa satu partisi
  (`o2` dan `o3`). (2) "Broker yang memilih partisi." Producer yang menghitungnya. (3) "Key itu
  harus unik." Justru key dipakai untuk mengelompokkan record yang urutannya harus terjaga.
  (4) "Key kosong sama dengan tanpa key."
- **Pendalaman:** [S] Partitioner bisa diganti (`partitioner.class`) atau partisi bisa ditentukan
  langsung di `ProducerRecord`. Keduanya memutus kaitan key ke partisi, jadi pakai dengan alasan.
  [B] Klien non-Java yang memakai hash berbeda (mis. CRC32) memetakan key yang sama ke partisi lain.
  TODO(verify): daftar library klien yang kompatibel dengan murmur2 Java.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Producer A (Java) dan producer B (layanan lain, juga murmur2) mengirim event
  dengan key `o1` ke topik 3 partisi. Di partisi mana keduanya mendarat, dan siapa yang menghitungnya?
- **Pertanyaan varian:** Kamu menghitung `partisi o7 3` di laptop dan hasilnya `0`. Di topik
  produksi, record dengan key `o7` ternyata ada di partisi `3`. Sebutkan hal yang bisa membuat
  prediksimu meleset.
- **Kriteria tuntas:** Partisi sama, dihitung masing-masing producer dengan rumus yang sama (broker
  tidak ikut menghitung). Varian: jumlah partisi topik produksi bukan 3 (di sini 6, karena `o7`
  jatuh di 3 pada 6 partisi), atau byte key berbeda (tipe data, serializer, spasi, tanda kutip),
  atau partitioner bukan bawaan / partisi diisi manual. Prediksi hanya sah bila byte key, jumlah
  partisi, dan partitioner sama dengan producer sebenarnya.
- **Jawaban keliru yang lazim:** "Broker membaca key lalu memutuskan partisinya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Enam record dengan key `o1..o6` ke topik 3 partisi. Apakah
  semua key mendarat di partisi berbeda? Bisakah kamu menebak partisinya tanpa broker?
- **Perintah:** (aplikasi lab dari Persiapan harus jalan: `nyala`)
  ```
  cd ~/labs/spring/7-02
  kc kafka-topics.sh --create --topic latihan-key --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  for k in 1 2 3 4 5 6; do echo "o$k:CREATED"; done | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-key --reader-property parse.key=true --reader-property key.separator=:
  baca latihan-key 6 | sort
  for k in o1 o2 o3 o4 o5 o6; do partisi $k 3; done
  partisi o3 4
  ```
- **Hasil diharapkan:** `baca` menampilkan `o1` di partisi 1, `o2`, `o3`, `o6` di partisi 2 (offset
  `0, 1, 2`), `o4` dan `o5` di partisi 0. `partisi` mencetak
  `key=o1 murmur2=-1005388381 partisi=1` dan seterusnya: nomor partisinya sama dengan hasil
  `baca` untuk keenam key. Angka `murmur2` bisa negatif, itu wajar. `partisi o3 4` memberi
  partisi `3`, bukan `2`: jumlah partisi ikut menentukan hasil (K3).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menghitung dengan tangan kenapa
  `-1005388381` menjadi partisi `1` pada 3 partisi (langkah `toPositive`, lalu `%`).
