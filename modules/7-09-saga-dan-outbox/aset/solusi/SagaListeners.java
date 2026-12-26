package lab.idp.checkout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Consumer saga. Aktif kalau lab.saga=true. Pola dari 7-04: ack sesudah proses (transaksi service sudah commit
 * saat method service kembali), ack-mode manual_immediate. Di sistem nyata tiap listener hidup di layanannya sendiri.
 */
@Component
@ConditionalOnProperty("lab.saga")
class SagaListeners {
    private final SagaService saga;

    SagaListeners(SagaService saga) {
        this.saga = saga;
    }

    @KafkaListener(topics = {"lab-saga-order", "lab-saga-inventory"}, groupId = "g-pay")
    void pembayaran(EventEnvelope e, Acknowledgment ack) {
        saga.bayar(e);
        ack.acknowledge();
    }

    @KafkaListener(topics = "lab-saga-payment", groupId = "g-inv")
    void inventory(EventEnvelope e, Acknowledgment ack) {
        saga.reservasi(e);
        ack.acknowledge();
    }

    @KafkaListener(topics = {"lab-saga-payment", "lab-saga-inventory"}, groupId = "g-ord")
    void order(EventEnvelope e, Acknowledgment ack) {
        saga.perbaruiOrder(e);
        ack.acknowledge();
    }
}
