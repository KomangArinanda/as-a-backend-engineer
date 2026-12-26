package lab.idp.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentGateway {

    private final RestClient http;

    public PaymentGateway(@Value("${app.gateway.url}") String url) {
        this.http = RestClient.create(url);
    }

    public void tagih(long orderId) {
        http.post()
                .uri("/charge?orderId={id}", orderId)
                .header("Idempotency-Key", "order-" + orderId)
                .retrieve()
                .toBodilessEntity();
    }
}
