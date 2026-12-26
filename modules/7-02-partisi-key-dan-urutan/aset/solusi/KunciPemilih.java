package lab.idp.checkout;

import org.springframework.stereotype.Component;

@Component
public class KunciPemilih {

    private static final int BUCKET = 64;

    public String kunci(OrderCreatedEvent event, String strategi) {
        return switch (strategi) {
            case "order" -> event.orderId();
            case "customer" -> event.customerId();
            case "customer-bucket" -> event.customerId() + "#" + Math.floorMod(event.orderId().hashCode(), BUCKET);
            case "null" -> null;
            default -> throw new IllegalArgumentException("strategi tidak dikenal: " + strategi);
        };
    }
}
