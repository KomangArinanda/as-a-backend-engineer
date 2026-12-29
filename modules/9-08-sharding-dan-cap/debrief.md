# Debrief

## Jelaskan balik
1. Apa beda partisi tabel dan sharding?
2. Apa ciri shard key yang baik?
3. Apa yang Anda korbankan saat memilih availability ketika jaringan putus?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Dompet digital kampus akan memakai empat shard. Fitur utamanya:
  melihat riwayat sendiri, transfer antar-mahasiswa, dan laporan total saldo untuk
  bagian keuangan. Saldo tidak boleh salah, tetapi poin hadiah boleh terlambat
  tampil. Rancang shard key, penanganan transfer dan laporan, perilaku saat
  jaringan antar-server putus, serta cara menambah shard nanti.
- **Kriteria tuntas:** (1) Kunci id mahasiswa (pemilik saldo). (2) Transfer bisa
  menyentuh dua shard, tidak otomatis atomic: perlu rancangan khusus (mis. catatan
  transfer dengan langkah yang bisa diulang) atau menaruh keduanya di shard yang
  sama. (3) Laporan scatter-gather, sebaiknya dari salinan. (4) Saldo memilih
  consistency (tolak bila ragu), poin boleh eventual. (5) Pakai bucket agar
  perpindahan sedikit.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Membedakan partisi tabel dan sharding.
- Memilih shard key dari pola akses dan mengenali hot shard.
- Menggabungkan hasil lintas shard dan menjelaskan rebalancing secara garis besar.
- Menjelaskan CAP saat terjadi partisi jaringan dan eventual consistency.
