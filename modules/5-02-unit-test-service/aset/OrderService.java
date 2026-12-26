package lab.idp.toko;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import lab.idp.toko.HitungOrder.Item;
import lab.idp.toko.PaymentClient.PembayaranGagalException;
import lab.idp.toko.Pesanan.Status;

public class OrderService {

    public static final Duration BATAS_BAYAR = Duration.ofHours(24);

    public static class StokTidakCukupException extends RuntimeException {
        public StokTidakCukupException(String kode) { super("stok tidak cukup: " + kode); }
    }

    public static class PesananTidakDitemukanException extends RuntimeException {
        public PesananTidakDitemukanException(long id) { super("pesanan tidak ditemukan: " + id); }
    }

    public static class TransisiTidakSahException extends RuntimeException {
        public TransisiTidakSahException(Status dari, Status ke) { super("transisi tidak sah: " + dari + " -> " + ke); }
    }

    private final OrderRepository repo;
    private final PaymentClient payment;
    private final HitungOrder hitung;
    private final Clock clock;

    public OrderService(OrderRepository repo, PaymentClient payment, HitungOrder hitung, Clock clock) {
        this.repo = repo;
        this.payment = payment;
        this.hitung = hitung;
        this.clock = clock;
    }

    public Pesanan buat(String pelanggan, List<Item> items) {
        var total = hitung.total(items);
        for (Item item : items) {
            if (repo.stok(item.kode()) < item.jumlah()) {
                throw new StokTidakCukupException(item.kode());
            }
        }
        for (Item item : items) {
            repo.ubahStok(item.kode(), -item.jumlah());
        }
        return repo.simpan(new Pesanan(pelanggan, items, total, clock.instant()));
    }

    public Pesanan bayar(long id) {
        var pesanan = ambil(id);
        pastikan(pesanan, Status.BARU, Status.DIBAYAR);
        try {
            pesanan.setReferensiBayar(payment.charge(id, pesanan.getTotal()));
            pesanan.setStatus(Status.DIBAYAR);
        } catch (PembayaranGagalException e) {
            kembalikanStok(pesanan);
            pesanan.setStatus(Status.GAGAL_BAYAR);
        }
        return repo.simpan(pesanan);
    }

    public Pesanan kirim(long id) {
        var pesanan = ambil(id);
        pastikan(pesanan, Status.DIBAYAR, Status.DIKIRIM);
        pesanan.setStatus(Status.DIKIRIM);
        return repo.simpan(pesanan);
    }

    public Pesanan batal(long id) {
        var pesanan = ambil(id);
        if (pesanan.getStatus() != Status.BARU && pesanan.getStatus() != Status.DIBAYAR) {
            throw new TransisiTidakSahException(pesanan.getStatus(), Status.DIBATALKAN);
        }
        if (pesanan.getStatus() == Status.DIBAYAR) {
            payment.refund(pesanan.getReferensiBayar());
        }
        kembalikanStok(pesanan);
        pesanan.setStatus(Status.DIBATALKAN);
        return repo.simpan(pesanan);
    }

    /** Membatalkan pesanan BARU yang lewat BATAS_BAYAR. Mengembalikan jumlah yang dibatalkan. */
    public int batalkanKedaluwarsa() {
        var batas = clock.instant().minus(BATAS_BAYAR);
        var kedaluwarsa = repo.cariBaruSebelum(batas);
        for (Pesanan pesanan : kedaluwarsa) {
            kembalikanStok(pesanan);
            pesanan.setStatus(Status.DIBATALKAN);
            repo.simpan(pesanan);
        }
        return kedaluwarsa.size();
    }

    private Pesanan ambil(long id) {
        return repo.cariById(id).orElseThrow(() -> new PesananTidakDitemukanException(id));
    }

    private void pastikan(Pesanan pesanan, Status harus, Status tujuan) {
        if (pesanan.getStatus() != harus) {
            throw new TransisiTidakSahException(pesanan.getStatus(), tujuan);
        }
    }

    private void kembalikanStok(Pesanan pesanan) {
        for (Item item : pesanan.getItems()) {
            repo.ubahStok(item.kode(), item.jumlah());
        }
    }
}
