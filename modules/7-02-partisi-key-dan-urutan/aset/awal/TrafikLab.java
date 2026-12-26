package lab.idp.checkout;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Trafik buatan yang selalu sama: 60% order milik satu pelanggan besar (c-001), sisanya 200 pelanggan. */
final class TrafikLab {
    private TrafikLab() {}

    static List<OrderCreatedEvent> buat(int jumlah) {
        List<OrderCreatedEvent> daftar = new ArrayList<>(jumlah);
        for (int i = 1; i <= jumlah; i++) {
            String orderId = String.format("o-%05d", i);
            String customerId = (i % 10 < 6) ? "c-001" : String.format("c-%03d", 2 + (i % 200));
            String eventId = UUID.nameUUIDFromBytes(orderId.getBytes(StandardCharsets.UTF_8)).toString();
            daftar.add(new OrderCreatedEvent(eventId, orderId, customerId, 10_000L + (i % 50) * 1_000L));
        }
        return daftar;
    }
}
