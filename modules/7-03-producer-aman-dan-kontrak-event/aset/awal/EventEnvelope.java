package lab.idp.checkout;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Amplop semua event: identitas dan versi di luar, data bisnis di dalam payload.
 * Payload berupa Map supaya consumer bisa membaca versi yang belum ia kenal tanpa gagal.
 */
public record EventEnvelope(String eventId, String type, int version, Instant occurredAt, Map<String, Object> payload) {

    /** Bangun amplop OrderCreated dari event bisnis. eventId stabil: order yang sama selalu menghasilkan eventId yang sama. */
    public static EventEnvelope orderCreated(OrderCreatedEvent e, int version) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", e.orderId());
        payload.put("customerId", e.customerId());
        payload.put("totalAmount", e.totalAmount());
        // TODO(lab): versi 2 menambah field "currency" (nilai "IDR"). Versi 3 mengubah totalAmount menjadi objek
        // {"amount": ..., "currency": "IDR"}. Keduanya dikerjakan di langkah skema pada lab.md.
        String eventId = UUID.nameUUIDFromBytes(e.orderId().getBytes(StandardCharsets.UTF_8)).toString();
        return new EventEnvelope(eventId, "OrderCreated", version, Instant.now(), payload);
    }
}
