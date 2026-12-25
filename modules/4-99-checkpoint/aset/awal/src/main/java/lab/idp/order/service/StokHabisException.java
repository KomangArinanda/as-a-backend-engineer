package lab.idp.order.service;

public class StokHabisException extends Exception {
    public StokHabisException(String produk) {
        super("stok tidak cukup: " + produk);
    }
}
