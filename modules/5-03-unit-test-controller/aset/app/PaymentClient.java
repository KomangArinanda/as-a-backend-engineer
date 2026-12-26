package lab.idp.toko;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Outbound ke payment gateway (disederhanakan). URL wajib lewat variabel lingkungan PAYMENT_URL. */
@Component
public class PaymentClient {

    private final String baseUrl;

    public PaymentClient(@Value("${PAYMENT_URL}") String baseUrl) {
        this.baseUrl = baseUrl;
        bukaKoneksi();
    }

    /** Simulasi: gateway nyata butuh waktu untuk membuka koneksi dan handshake saat startup. */
    private static void bukaKoneksi() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public boolean tagih(Long orderId, BigDecimal jumlah) {
        return baseUrl != null && jumlah.signum() > 0;
    }
}
