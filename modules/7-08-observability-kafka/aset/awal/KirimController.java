package lab.idp.checkout;

import java.util.concurrent.atomic.AtomicInteger;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class KirimController {
    private static final Logger log = LoggerFactory.getLogger(KirimController.class);
    private final KafkaTemplate<String, EventEnvelope> kafka;

    KirimController(KafkaTemplate<String, EventEnvelope> kafka) {
        this.kafka = kafka;
    }

    /**
     * Kirim N event OrderCreated. Bawaan: key = orderId (tersebar ke semua partisi).
     * kunci=<teks>: semua event memakai key yang sama, jadi masuk satu partisi.
     * jeda = milidetik antar send. Header jejak diambil dari MDC lewat Jejak.headerKeluar().
     */
    @PostMapping("/kirim")
    String kirim(@RequestParam String topik, @RequestParam(defaultValue = "100") int jumlah,
                 @RequestParam(required = false) String kunci, @RequestParam(defaultValue = "0") int jeda)
            throws InterruptedException {
        AtomicInteger ok = new AtomicInteger(), gagal = new AtomicInteger();
        var semua = new java.util.ArrayList<java.util.concurrent.CompletableFuture<?>>();
        for (OrderCreatedEvent e : TrafikLab.buat(jumlah)) {
            EventEnvelope amplop = EventEnvelope.orderCreated(e, 1);
            String key = kunci != null ? kunci : e.orderId();
            var rec = new ProducerRecord<String, EventEnvelope>(topik, null, null, key, amplop, Jejak.headerKeluar());
            semua.add(kafka.send(rec).whenComplete((r, ex) -> (ex == null ? ok : gagal).incrementAndGet()));
            if (jeda > 0) Thread.sleep(jeda);
        }
        try {
            java.util.concurrent.CompletableFuture.allOf(semua.toArray(new java.util.concurrent.CompletableFuture[0])).join();
        } catch (RuntimeException ignored) { // kegagalan sudah dihitung di callback
        }
        log.info("kirim selesai topik={} jumlah={} ok={} gagal={}", topik, jumlah, ok, gagal);
        return "topik=" + topik + " dikirim=" + jumlah + " ok=" + ok + " gagal=" + gagal + "\n";
    }
}
