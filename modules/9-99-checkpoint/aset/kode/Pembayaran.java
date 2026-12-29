package lab.idp.toko;

import org.springframework.stereotype.Component;

// Tiruan layanan pembayaran milik pihak lain. Lamanya diatur lewat /admin/bayar.
// Pihak lain itu di luar kendali Anda: jangan mengubah berkas ini.
@Component
public class Pembayaran {

    private volatile long lamaMs = 200;

    public void atur(long ms) {
        lamaMs = ms;
    }

    public void tagih() {
        try {
            Thread.sleep(lamaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
