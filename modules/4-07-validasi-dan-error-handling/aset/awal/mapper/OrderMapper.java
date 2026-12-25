package lab.idp.toko.mapper;

import lab.idp.toko.dto.OrderResponse;
import lab.idp.toko.dto.OrderSummary;
import lab.idp.toko.entity.Order;
import org.springframework.stereotype.Component;

// Pemetaan manual (4-06 K4: sah untuk DTO sedikit), supaya starter ini tidak butuh MapStruct.
@Component
public class OrderMapper {

    public OrderResponse toResponse(Order o) {
        return new OrderResponse(o.getId(), o.getOrderNo(), o.getCustomer().getFullName(), o.getStatus(),
                o.getTotalAmount(), o.getCreatedAt(), o.getItems().stream()
                        .map(i -> new OrderResponse.Item(i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                        .toList());
    }

    public OrderSummary toSummary(Order o) {
        return new OrderSummary(o.getId(), o.getOrderNo(), o.getCustomer().getFullName(), o.getStatus(),
                o.getTotalAmount(), o.getCreatedAt());
    }
}
