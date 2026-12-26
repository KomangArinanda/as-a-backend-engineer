package lab.idp.checkout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/** Consumer checkout untuk lab 7-04. Aktif kalau lab.konsumen=true. Idempotency baru di 7-05, retry dan DLQ di 7-06. */
@Component
@ConditionalOnProperty("lab.konsumen")
class PemrosesPesanan {
    private final JejakLab jejak;

    PemrosesPesanan(JejakLab jejak) {
        this.jejak = jejak;
    }

    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group}", concurrency = "${lab.concurrency:1}")
    void terima(EventEnvelope e, @Header(name = KafkaHeaders.ACKNOWLEDGMENT, required = false) Acknowledgment ack,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topik,
                @Header(KafkaHeaders.RECEIVED_PARTITION) int partisi, @Header(KafkaHeaders.OFFSET) long offset) {
        if (ack != null && jejak.ackAwal()) ack.acknowledge(); // percobaan: ack SEBELUM diproses
        jejak.proses(topik, partisi, offset, e);
        // TODO(lab): saat ack mode manual, panggil acknowledge pada objek ack di titik yang aman (ack bisa null kalau ack mode bukan manual).
    }
}
