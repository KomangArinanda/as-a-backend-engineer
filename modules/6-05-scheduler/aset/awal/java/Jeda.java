package lab.idp.jadwal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Meniru pekerjaan lambat per order. Panggil sesudah order dibaca, sebelum diubah. */
@Component
public class Jeda {
    private final long ms;

    Jeda(@Value("${app.jeda-ms:0}") long ms) {
        this.ms = ms;
    }

    public void perOrder(long orderId) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("dihentikan di order " + orderId, e);
        }
    }
}
