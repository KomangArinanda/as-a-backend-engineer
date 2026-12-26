package lab.idp.checkout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Consumer checkout dengan retry non-blocking (K4). Aktif kalau lab.retry=topik. Isinya sama dengan PemrosesPesanan,
 * ditambah @RetryableTopic dan @DltHandler.
 */
@Component
@ConditionalOnProperty(name = "lab.retry", havingValue = "topik")
class PemrosesPesananRetry {
    private static final Logger log = LoggerFactory.getLogger(PemrosesPesananRetry.class);
    private final PemrosesEvent layanan;
    private final JejakLab jejak;

    PemrosesPesananRetry(PemrosesEvent layanan, JejakLab jejak) {
        this.layanan = layanan;
        this.jejak = jejak;
    }

    // TODO(lab): tambah @RetryableTopic di sini (K4)
    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group}")
    void terima(EventEnvelope e, @Header(name = KafkaHeaders.ACKNOWLEDGMENT, required = false) Acknowledgment ack,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topik,
                @Header(KafkaHeaders.RECEIVED_PARTITION) int partisi, @Header(KafkaHeaders.OFFSET) long offset) {
        layanan.proses(e);
        jejak.setelahCommit(topik, partisi, offset, e);
        if (ack != null) ack.acknowledge();
    }

    // TODO(lab): tambah @DltHandler yang mencatat record yang menyerah (K4)
}
