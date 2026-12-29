package lab.idp.kasir;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Tiruan layanan pembayaran milik pihak lain yang lambat menjawab.
@Component
public class Gateway {

    private final Duration jeda;

    public Gateway(@Value("${lab.gateway.jeda}") Duration jeda) {
        this.jeda = jeda;
    }

    public void tagih(int jumlah) {
        try {
            Thread.sleep(jeda);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
