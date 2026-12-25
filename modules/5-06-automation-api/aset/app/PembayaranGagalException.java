package lab.idp.toko;

/** Outbound ke payment gateway gagal. bisaDiulang: layak dicoba lagi (5xx, timeout), bukan 4xx atau respons rusak. */
public class PembayaranGagalException extends RuntimeException {

    private final boolean bisaDiulang;

    public PembayaranGagalException(String pesan, boolean bisaDiulang, Throwable sebab) {
        super(pesan, sebab);
        this.bisaDiulang = bisaDiulang;
    }

    public boolean bisaDiulang() {
        return bisaDiulang;
    }
}
