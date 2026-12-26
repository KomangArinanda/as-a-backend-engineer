# Debrief

## Jelaskan balik
1. Kenapa `this.kirim()` tidak async, dan bagaimana memperbaikinya?
2. Urutan tumbuhnya pool, dan akibat antrean tanpa batas?
3. Apa yang dibawa `TaskDecorator`, dan kenapa harus memulihkan?
4. Dua setelan apa yang membuat antrean selamat saat shutdown, dan kapan tetap gagal?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim memakai `@Async` untuk memotong saldo poin dan mengirim webhook ke mitra
  sesudah pembayaran. Executor: core 20, max 100, queue 100000. Mitra kadang lambat. Sesudah
  deploy, sebagian poin tidak terpotong, dan tidak ada error di log." Jelaskan penyebab yang
  mungkin dan rancang ulang.
- **Kriteria tuntas:** (1) Antrean sangat besar: max tidak terpakai, tugas menumpuk di memori,
  hilang saat shutdown atau crash. (2) Poin adalah data bisnis: simpan dalam transaksi pembayaran,
  bukan antrean memori. (3) Webhook: timeout, batas konkurensi, pekerjaan durable (outbox), dan
  idempotency. (4) Kegagalan harus tercatat dan bisa diulang. TODO(mentor): bobot tiap poin.
