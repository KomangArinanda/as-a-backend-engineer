package lab.idp.checkout;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consumer kecil untuk lab ini. Aktif kalau lab.consumer=true. Consumer group, offset, dan commit
 * dibahas di 7-04: di sini kita hanya memakainya. Satu event butuh jedaMs milidetik, bisa diubah saat jalan.
 */
@Component
@RestController
@ConditionalOnProperty("lab.consumer")
class Penerima {
    private static final Logger log = LoggerFactory.getLogger(Penerima.class);
    private final AtomicLong jedaMs = new AtomicLong(0);
    private final AtomicInteger diproses = new AtomicInteger();

    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group:pemroses}")
    void terima(EventEnvelope e) throws InterruptedException {
        if (jedaMs.get() > 0) Thread.sleep(jedaMs.get());
        diproses.incrementAndGet();
        log.info("proses eventId={} order={}", e.eventId(), e.payload().get("orderId"));
    }

    @PostMapping("/lab/jeda")
    String atur(@RequestParam long ms) {
        jedaMs.set(ms);
        return "jeda_ms=" + ms + "\n";
    }

    @GetMapping("/lab/hitung")
    String hitung() {
        return "diproses=" + diproses + " jeda_ms=" + jedaMs + "\n";
    }
}
