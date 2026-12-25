package lab.idp.toko.checkout;

public class PembayaranDitolakException extends RuntimeException {
    public PembayaranDitolakException(String alasan) {
        super(alasan);
    }
}
