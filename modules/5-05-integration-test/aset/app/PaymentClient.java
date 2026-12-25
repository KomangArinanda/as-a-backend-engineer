package lab.idp.toko;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Outbound HTTP ke payment gateway. URL wajib lewat properti payment.url (tanpa bawaan).
 * 5xx dan timeout dicoba ulang sampai maxPercobaan. 4xx dan respons rusak tidak dicoba ulang.
 */
@Component
public class PaymentClient {

    record PaymentRequest(String orderNo, BigDecimal amount) {
    }

    record PaymentResponse(String status, String ref) {
    }

    private final RestClient rest;
    private final int maxPercobaan;

    public PaymentClient(RestClient.Builder builder,
            @Value("${payment.url}") String url,
            @Value("${payment.timeout-ms:2000}") long timeoutMs,
            @Value("${payment.max-percobaan:2}") int maxPercobaan) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.rest = builder.baseUrl(url).requestFactory(factory).build();
        this.maxPercobaan = maxPercobaan;
    }

    /** Mengembalikan referensi pembayaran, atau melempar PembayaranGagalException. */
    public String tagih(String orderNo, BigDecimal jumlah) {
        PembayaranGagalException terakhir = null;
        for (int i = 1; i <= maxPercobaan; i++) {
            try {
                return panggil(orderNo, jumlah);
            } catch (PembayaranGagalException e) {
                if (!e.bisaDiulang()) {
                    throw e;
                }
                terakhir = e;
            }
        }
        throw terakhir;
    }

    private String panggil(String orderNo, BigDecimal jumlah) {
        try {
            PaymentResponse r = rest.post().uri("/payments")
                    .header("Idempotency-Key", orderNo)
                    .body(new PaymentRequest(orderNo, jumlah))
                    .retrieve()
                    .body(PaymentResponse.class);
            if (r == null || !"APPROVED".equals(r.status()) || r.ref() == null) {
                throw new PembayaranGagalException("respons gateway tidak valid", false, null);
            }
            return r.ref();
        } catch (HttpServerErrorException e) {
            throw new PembayaranGagalException("gateway error " + e.getStatusCode().value(), true, e);
        } catch (HttpClientErrorException e) {
            throw new PembayaranGagalException("gateway menolak " + e.getStatusCode().value(), false, e);
        } catch (ResourceAccessException e) {
            throw new PembayaranGagalException("gateway tidak terjangkau atau timeout", true, e);
        } catch (RestClientException e) {
            throw new PembayaranGagalException("respons gateway tidak terbaca", false, e);
        }
    }
}
