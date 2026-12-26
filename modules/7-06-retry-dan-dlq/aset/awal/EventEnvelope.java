package lab.idp.checkout;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Amplop event (dari 7-03). Versi 1 sampai 3 sudah ada. */
public record EventEnvelope(String eventId, String type, int version, Instant occurredAt, Map<String, Object> payload) {

    public static EventEnvelope orderCreated(OrderCreatedEvent e, int version) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", e.orderId());
        payload.put("customerId", e.customerId());
        // versi 3 mengubah tipe totalAmount dari angka menjadi objek: perubahan yang merusak consumer lama
        payload.put("totalAmount", version >= 3 ? Map.of("amount", e.totalAmount(), "currency", "IDR") : e.totalAmount());
        if (version == 2) payload.put("currency", "IDR");
        String eventId = UUID.nameUUIDFromBytes(e.orderId().getBytes(StandardCharsets.UTF_8)).toString();
        return new EventEnvelope(eventId, "OrderCreated", version, Instant.now(), payload);
    }
}
