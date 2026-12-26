# Debrief

## Jelaskan balik
1. Bagaimana key menjadi nomor partisi, dan siapa yang menghitungnya?
2. Di mana urutan dijamin dan di mana tidak? Apa yang membuat satu order tetap berurutan?
3. Apa yang terjadi pada key dan event lama saat partisi dinaikkan, dan kenapa tidak bisa diturunkan?
4. Bagaimana kamu memilih key, dan tanda apa yang menunjukkan hot partition?
5. Apa hubungan jumlah partisi dengan jumlah consumer yang bekerja?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan pengiriman memproses event `ShipmentUpdated` dengan key `warehouseId`.
  Ada 4 gudang, satu gudang pusat menyumbang 70% event. Topik 4 partisi dan 4 instance consumer,
  tetapi satu instance selalu jenuh dan lag-nya naik saat promo. Tim mengusulkan: naikkan partisi
  jadi 12 dan scale ke 12 instance. Jelaskan kenapa usulan itu tidak menyelesaikan masalah,
  tunjukkan cara memeriksanya, dan rancang perbaikan beserta risikonya pada urutan event."
- **Kriteria tuntas:** (1) Key `warehouseId` punya 4 nilai: paling banyak 4 partisi terpakai, dan
  gudang pusat selalu satu partisi, jadi menambah partisi tidak membantu. (2) Pemeriksaan:
  `kafka-get-offsets` atau lag per partisi, dan sebaran key. (3) Perbaikan: key yang lebih halus
  (mis. `shipmentId`, atau `warehouseId` dengan bucket) disertai analisis urutan apa yang
  dibutuhkan (per paket, bukan per gudang). (4) Menyebut bahwa mengubah key atau jumlah partisi
  di topik berisi mengubah pemetaan dan butuh migrasi ke topik baru, dengan kuras lag lebih
  dulu. (5) Menyebut consumer tetap harus tahan salah urut lintas-key. TODO(mentor): bobot tiap
  poin dan batas "cukup".
