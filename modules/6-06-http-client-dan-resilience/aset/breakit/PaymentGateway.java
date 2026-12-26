package lab.idp.bayar;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentGateway {

    public record Charge(String chargeId, String orderId, long amount) {}

    record ChargeRequest(String orderId, long amount) {}

    private final RestClient http;

    PaymentGateway(RestClient.Builder builder, @Value("${payment.base-url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    // "Supaya tahan gangguan, coba lagi saja."
    @Retryable(maxRetries = 2, delay = 200)
    public Charge charge(String orderId, long amount) {
        return http.post().uri("/charges")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChargeRequest(orderId, amount))
                .retrieve()
                .body(Charge.class);
    }
}
