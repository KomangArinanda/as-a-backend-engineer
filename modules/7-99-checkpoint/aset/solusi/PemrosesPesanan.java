package lab.idp.checkout;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/** Consumer layanan fulfillment: tiga partisi, tiga thread, ack manual per record (7-04). */
@Component
class PemrosesPesanan {
    private final PemrosesEvent layanan;

    PemrosesPesanan(PemrosesEvent layanan) {
        this.layanan = layanan;
    }

    @KafkaListener(topics = OrderService.TOPIK, groupId = "g-cp", concurrency = "3")
    void terima(EventEnvelope e, Acknowledgment ack) {
        layanan.proses(e);   // transaksi: commit saat kembali
        ack.acknowledge();   // ack SESUDAH commit
    }
}
