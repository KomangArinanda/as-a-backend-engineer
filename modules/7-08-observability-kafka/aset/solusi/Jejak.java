package lab.idp.checkout;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.MDC;

final class Jejak {
    static final String HEADER_ID = "correlation-id";
    static final String HEADER_TRACE = "traceparent";

    private Jejak() {}

    static List<Header> headerKeluar() {
        String id = MDC.get("correlationId");
        if (id == null) return List.of();
        String traceId = UUID.randomUUID().toString().replace("-", "");
        String spanId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String traceparent = "00-" + traceId + "-" + spanId + "-01";
        return List.of(
                new RecordHeader(HEADER_ID, id.getBytes(StandardCharsets.UTF_8)),
                new RecordHeader(HEADER_TRACE, traceparent.getBytes(StandardCharsets.UTF_8)));
    }

    static void pasangMdc(ConsumerRecord<?, ?> record) {
        Header id = record.headers().lastHeader(HEADER_ID);
        if (id != null) MDC.put("correlationId", new String(id.value(), StandardCharsets.UTF_8));
        Header tp = record.headers().lastHeader(HEADER_TRACE);
        if (tp != null) {
            String[] bagian = new String(tp.value(), StandardCharsets.UTF_8).split("-");
            if (bagian.length == 4) MDC.put("traceId", bagian[1]);
        }
    }

    static void bersihkanMdc() {
        MDC.remove("correlationId");
        MDC.remove("traceId");
    }
}
