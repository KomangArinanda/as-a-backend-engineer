package lab.idp.checkout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.kafka.annotation.BackOff;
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

    @RetryableTopic(attempts = "4", backOff = @BackOff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLQ",
            numPartitions = "${lab.partisi-retry:1}", exclude = DataTidakValidException.class)
    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group}")
    void terima(EventEnvelope e, @Header(name = KafkaHeaders.ACKNOWLEDGMENT, required = false) Acknowledgment ack,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topik,
                @Header(KafkaHeaders.RECEIVED_PARTITION) int partisi, @Header(KafkaHeaders.OFFSET) long offset) {
        layanan.proses(e);
        jejak.setelahCommit(topik, partisi, offset, e);
        if (ack != null) ack.acknowledge();
    }

    @DltHandler
    void menyerah(EventEnvelope e, @Header(KafkaHeaders.RECEIVED_TOPIC) String topik, @Header(KafkaHeaders.OFFSET) long offset) {
        log.error("DLT menerima {}@{} orderId={}", topik, offset, e.payload().get("orderId"));
    }
}
