package lab.idp.checkout;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consumer kecil untuk lab ini saja. Consumer sungguhan dibahas di 7-04. Aktif kalau lab.consumer=true. */
@Component
@RestController
@ConditionalOnProperty("lab.consumer")
class PenerimaLab {
    private static final Logger log = LoggerFactory.getLogger(PenerimaLab.class);
    private final Map<Integer, Integer> perVersi = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;

    PenerimaLab(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group:penerima}")
    void terima(EventEnvelope e) {
        // Consumer ini hanya mengenal payload OrderCreated versi 1: orderId, customerId, totalAmount (angka).
        OrderCreatedEvent o = mapper.convertValue(e.payload(), OrderCreatedEvent.class);
        perVersi.merge(e.version(), 1, Integer::sum);
        log.info("terima eventId={} type={} v={} order={} total={}", e.eventId(), e.type(), e.version(), o.orderId(), o.totalAmount());
    }

    @GetMapping("/terima")
    String hitung() {
        return "perVersi=" + perVersi + "\n";
    }
}
