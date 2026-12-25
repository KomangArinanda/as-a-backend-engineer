package lab.idp.toko.checkout;

import java.math.BigDecimal;
import java.util.List;

public record CheckoutRequest(Long customerId, List<Item> items) {
    public record Item(String produk, int jumlah, BigDecimal harga) {}
}
