package lab.idp.toko;

public class OrderTidakDitemukanException extends RuntimeException {
    public OrderTidakDitemukanException(Long id) {
        super("order " + id + " tidak ditemukan");
    }
}
