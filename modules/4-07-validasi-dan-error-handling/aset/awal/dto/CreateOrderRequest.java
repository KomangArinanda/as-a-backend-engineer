package lab.idp.toko.dto;

import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(Long customerId, List<Item> items) {

    public record Item(String productName, int quantity, BigDecimal unitPrice) {}
}
