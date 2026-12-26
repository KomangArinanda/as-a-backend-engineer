package lab.idp.checkout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/** Consumer checkout untuk lab 7-06. Aktif kalau lab.konsumen=true dan lab.retry bukan topik (itu PemrosesPesananRetry). Transaksi ada di PemrosesEvent, ack di sini, sesudah commit. */
@Component
@ConditionalOnExpression("${lab.konsumen:false} and !'${lab.retry:bawaan}'.equals('topik')")
class PemrosesPesanan {
    private final PemrosesEvent layanan;
    private final JejakLab jejak;

    PemrosesPesanan(PemrosesEvent layanan, JejakLab jejak) {
        this.layanan = layanan;
        this.jejak = jejak;
    }

    @KafkaListener(topics = "${lab.topik}", groupId = "${lab.group}", concurrency = "${lab.concurrency:1}")
    void terima(EventEnvelope e, @Header(name = KafkaHeaders.ACKNOWLEDGMENT, required = false) Acknowledgment ack,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topik,
                @Header(KafkaHeaders.RECEIVED_PARTITION) int partisi, @Header(KafkaHeaders.OFFSET) long offset) {
        layanan.proses(e);                          // transaksi: commit saat kembali
        jejak.setelahCommit(topik, partisi, offset, e);
        if (ack != null) ack.acknowledge();         // ack SESUDAH commit
    }
}
