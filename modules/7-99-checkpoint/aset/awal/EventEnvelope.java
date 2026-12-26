package lab.idp.checkout;

import java.time.Instant;
import java.util.Map;

/** Amplop semua event (dari 7-03): identitas dan versi di luar, data bisnis di dalam payload. */
public record EventEnvelope(String eventId, String type, int version, Instant occurredAt, Map<String, Object> payload) {}
