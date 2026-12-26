# Debrief

## Jelaskan balik
1. Dengan kata sendiri: di tes service, apa yang nyata dan apa yang di-mock, dan pertanyaan
   apa yang dijawab level ini? Sebut satu bug yang tidak mungkin ia tangkap.
2. Apa beda stub, spy, fake, dan mock, dan kapan kamu memilih tes state dibanding tes
   interaksi?
3. Kenapa jalur gagal di `bayar` (kompensasi) harus punya tes sendiri, dan apa yang kamu
   tegaskan selain status?
4. Dari Break-it 1: kenapa tes yang penuh `verify(any())` hijau padahal stok bocor, dan
   bagaimana kamu menulis ulang tes itu?
5. Kapan sebuah mock tergolong berlebihan? Beri dua contoh dari modul ini.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "`LayananLangganan.perpanjang` menagih lewat `PaymentClient` lalu memperpanjang masa
  aktif. Semua tes service hijau. Tiga keluhan datang. Pertama, dua klik yang hampir bersamaan
  menagih anggota dua kali. Kedua, sesudah library pembayaran diganti, layanan di seberang menerima
  jumlah seratus kali lebih kecil: ia membaca angka dalam sen, aplikasi mengirim rupiah. Ketiga,
  masa tenggang 7 hari yang hanya berlaku untuk perpanjangan pertama ternyata diberikan di semua
  perpanjangan." Untuk tiap keluhan: kenapa suite lama tidak melihatnya, level tes yang tepat, tes
  pertama yang kamu tulis, dan perubahan desain atau kebiasaan tim.
- **Kriteria tuntas:** (1) Tes dengan mock berjalan satu per satu dan tidak punya database, jadi
  balapan tidak muncul. Level: integration test dengan database nyata dan dua permintaan paralel
  (5-05). Desain: kunci atau constraint unik / idempotency key sebelum menagih. (2) `PaymentClient`
  di-mock, jadi adapternya tidak pernah jalan. Level: tes adapter terhadap server HTTP tiruan yang
  memeriksa isi permintaan (tiruan HTTP baru
  dibahas di 5-05; "jalankan adapter asli dan periksa yang keluar" sudah cukup). Desain: satuan uang eksplisit di interface, konversi di satu tempat.
  (3) Aturan bisnis tidak punya tes pembeda. Level: unit service, `Clock.fixed`: pertama vs kedua,
  hari ke-7 vs ke-8. Buktikan bisa gagal dengan merusak kodenya. TODO(mentor): menyebut insiden
  nyata dari tim bila ada.
