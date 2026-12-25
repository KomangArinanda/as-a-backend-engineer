package lab.idp.toko.checkout;

public class StokHabisException extends Exception {
    public StokHabisException(String produk) {
        super("stok tidak cukup: " + produk);
    }
}
