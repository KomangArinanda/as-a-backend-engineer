package lab.idp.checkout;

import java.util.concurrent.CompletableFuture;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

/** Satu-satunya pintu keluar event ke Kafka. Dipakai oleh OrderService dan OutboxPoller. */
@Component
class PenerbitEvent {
    private final KafkaTemplate<String, EventEnvelope> kafka;

    PenerbitEvent(KafkaTemplate<String, EventEnvelope> kafka) {
        this.kafka = kafka;
    }

    CompletableFuture<SendResult<String, EventEnvelope>> kirim(String topik, String agregat, EventEnvelope e) {
        return kafka.send(topik, e.eventId(), e);
    }
}
