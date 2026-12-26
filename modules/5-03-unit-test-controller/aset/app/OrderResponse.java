package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Instant;

/** Bentuk JSON yang dijanjikan ke klien. Tidak ada catatanInternal. */
public record OrderResponse(Long id, Long customerId, String status, BigDecimal total, Instant dibuat) {

    public static OrderResponse dari(Order o) {
        return new OrderResponse(o.id(), o.customerId(), o.status().name(), o.total(), o.dibuat());
    }
}
