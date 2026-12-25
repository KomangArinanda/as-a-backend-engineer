package lab.idp.toko.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(Long id, String orderNo, String customerName, String status,
        BigDecimal totalAmount, OffsetDateTime createdAt, List<Item> items) {

    public record Item(String productName, int quantity, BigDecimal unitPrice) {}
}
