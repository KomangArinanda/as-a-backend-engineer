package lab.idp.toko;

import java.math.BigDecimal;

/** Batas ke layanan pembayaran (HTTP di produksi). Selalu di-mock di tes service. */
public interface PaymentClient {

    /** Menarik dana. Mengembalikan referensi pembayaran. Melempar PembayaranGagalException kalau ditolak. */
    String charge(long pesananId, BigDecimal jumlah);

    void refund(String referensi);

    class PembayaranGagalException extends RuntimeException {
        public PembayaranGagalException(String alasan) { super(alasan); }
    }
}
