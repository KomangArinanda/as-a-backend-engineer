# Debrief

## Jelaskan balik
1. Kenapa kode yang benar di tes satu thread bisa merusak data di production?
   Jelaskan dengan contoh stok, tanpa menyebut istilah yang tidak kamu pahami.
2. Kenapa antrean pool dibatasi dan timeout dipasang? Apa yang terjadi di
   service-mu kalau tidak?
3. Apa yang berubah dengan virtual thread, dan apa yang tidak berubah?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Service pembayaran kamu punya cache saldo di `ConcurrentHashMap`.
  Kodenya: `if (!cache.containsKey(id)) cache.put(id, hitungSaldo(id));`.
  Setelah traffic naik, kadang dua request untuk user yang sama saling
  menimpa saldo yang berbeda, dan memori heap pelan-pelan naik karena cache
  tidak pernah dikosongkan. Apa dua masalah itu, bagaimana kamu
  membuktikannya, dan bagaimana kamu memperbaikinya?
- **Kriteria tuntas:** Mengenali dua masalah terpisah. (1) Cek-lalu-ubah di
  atas map yang thread-safe tetap tidak atomik: dua thread bisa lolos cek
  bersamaan. Perbaikan: `computeIfAbsent` atau `compute`. Pembuktian: tes
  banyak thread yang memeriksa invarian. (2) Cache tanpa batas adalah leak
  (`2-03`): tiap id tetap terjangkau. Pembuktian: histogram kelas atau heap
  dump, memori setelah GC tidak turun. Perbaikan: cache berbatas dengan ukuran
  maksimum dan TTL. Bonus: menyebut bahwa kalau saldo juga disimpan di DB, race
  di level data butuh lock atau constraint DB (Track 4).
