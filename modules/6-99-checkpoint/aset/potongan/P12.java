// Tagihan bulanan "tiap tanggal 1 pukul 00.00 waktu Jakarta".
// Server berjalan dengan zona waktu UTC. Tidak ada pengaturan spring.task.scheduling.
@Scheduled(cron = "0 0 0 1 * *")
public void tagihanBulanan() {
    for (var p : pelanggan.semua()) {       // puluhan menit
        tagihan.buat(p.id(), p.total());    // INSERT tanpa kunci unik
    }
}

@Scheduled(fixedRate = 10_000)
public void cekPembayaranTertunda() { pembayaran.cek(); }
