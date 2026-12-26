package lab.idp.toko;

public class StatusTidakValidException extends RuntimeException {

    public StatusTidakValidException(Order.Status sekarang) {
        super("Order berstatus " + sekarang + ", hanya BARU yang bisa dibayar");
    }

    public StatusTidakValidException(String pesan) {
        super(pesan);
    }
}
