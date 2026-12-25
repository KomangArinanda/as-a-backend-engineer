package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Objek domain. catatanInternal TIDAK boleh keluar lewat API. */
public record Order(Long id, Long customerId, StatusOrder status, List<BuatOrderRequest.ItemRequest> items,
        BigDecimal total, Instant dibuat, String catatanInternal) {

    public Order denganStatus(StatusOrder baru) {
        return new Order(id, customerId, baru, items, total, dibuat, catatanInternal);
    }
}
