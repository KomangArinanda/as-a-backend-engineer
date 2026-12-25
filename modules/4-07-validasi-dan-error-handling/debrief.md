# Debrief

## Jelaskan balik
1. Di mana validasi bentuk tinggal, di mana aturan bisnis, dan apa peran constraint database?
2. Kenapa satu advice lebih baik daripada `try-catch` per controller?
3. Untuk `400`, `422`, `409`, `500`: apa yang sebaiknya dilakukan klien?
4. Perubahan API mana yang aman, mana yang mematahkan?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sistem transfer dompet digital: `POST /transfers` berisi rekening tujuan, nominal,
  dan catatan. Saldo harus cukup, ada batas harian, dan klien mobile mengulang permintaan saat
  jaringan putus. Mitra juga mengirim transfer lewat berkas CSV. Draf rekanmu: `if` di controller,
  semua kegagalan `200` dengan `ok:false`, dan `message` diisi `ex.getMessage()`." Rancang ulang:
  apa divalidasi di mana, status tiap kegagalan, bentuk body error, dan apa yang dijaga database.
- **Kriteria tuntas:** (1) Bentuk (nominal positif, format rekening) di DTO; saldo dan batas
  harian di service dalam satu transaksi (3-07), bukan di validator. (2) Status beralasan dan
  konsisten: `400` bentuk, `422`/`409` aturan atau keadaan, `404` tidak ada, `500` generik ber-id.
  (3) Problem Details dengan `errors` per field, tanpa isi internal. (4) CSV memakai aturan yang
  sama, plus constraint database sebagai jaring terakhir. (5) Menyebut pengulangan permintaan
  (idempotency). TODO(mentor): bobot tiap poin dan batas "cukup".
