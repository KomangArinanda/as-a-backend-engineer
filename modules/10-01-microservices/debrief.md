# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang didapat dan apa yang dibayar saat katalog dipisahkan?
2. Mengapa service lain tidak boleh membaca database katalog?
3. Apa yang terjadi pada thread ketika pihak yang dipanggil menggantung?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi kantin kampus: menu dan stok, pemesanan, pembayaran lewat pihak lain yang kadang lambat,
  dan notifikasi "pesanan siap". Dikerjakan 3 orang. Usulkan bentuk aplikasinya, pemilik tiap data, komunikasi
  yang sync dan async, sikap saat pembayaran lambat, dan tulis ringkas sebagai ADR.
- **Kriteria tuntas:** (1) Bentuk dipilih dengan alasan dan biaya (monolit modular wajar). (2) Tiap data satu
  pemilik. (3) Pembayaran sync dengan timeout, notifikasi async. (4) Pembayaran yang tidak terjawab tidak dianggap
  berhasil maupun dikarang; statusnya ditandai menunggu lalu dicek, tanpa retry membabi buta. (5) ADR memuat
  konteks, pilihan, keputusan, konsekuensi.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Membandingkan monolit modular dan microservices beserta biayanya.
- Memisahkan satu modul dengan database sendiri dan membuktikannya.
- Menjelaskan kegagalan berantai dan menahannya dengan timeout dan fallback.
- Menulis ADR dengan keempat bagiannya.
