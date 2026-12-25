package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Bentuk JSON yang dijanjikan ke klien. Dibuat di dalam transaksi supaya items bisa dibaca. */
public record OrderResponse(Long id, String orderNo, String status, BigDecimal total, Instant dibuat,
        String paymentRef, List<ItemResponse> items) {

    public record ItemResponse(String produk, int jumlah, BigDecimal harga) {
    }

    public static OrderResponse dari(Order o) {
        List<ItemResponse> items = o.getItems().stream()
                .map(i -> new ItemResponse(i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(o.getId(), o.getOrderNo(), o.getStatus().name(), o.getTotalAmount(),
                o.getCreatedAt(), o.getPaymentRef(), items);
    }
}
