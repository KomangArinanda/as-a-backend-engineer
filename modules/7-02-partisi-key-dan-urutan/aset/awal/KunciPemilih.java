package lab.idp.checkout;

import org.springframework.stereotype.Component;

/** Pilih key record untuk tiap strategi. Mengembalikan null berarti record tanpa key. */
@Component
public class KunciPemilih {

    public String kunci(OrderCreatedEvent event, String strategi) {
        return switch (strategi) {
            case "order" -> event.orderId();
            case "null" -> null;
            // TODO(lab): "customer" = customerId, "customer-bucket" = customerId + "#" + bucket dari orderId
            default -> throw new UnsupportedOperationException("belum ada strategi: " + strategi);
        };
    }
}
