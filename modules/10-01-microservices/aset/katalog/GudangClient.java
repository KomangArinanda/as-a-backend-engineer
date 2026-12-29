package lab.idp.katalog;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Bertanya ke service gudang. Bila gagal, jawaban cadangan dipakai. */
@Component
class GudangClient {
    private final RestClient http;

    GudangClient(@Value("${gudang.url}") String url,
                 @Value("${gudang.connect-timeout}") Duration connect,
                 @Value("${gudang.read-timeout}") Duration read) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connect);
        factory.setReadTimeout(read);
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    String estimasi() {
        try {
            return http.get().uri("/estimasi").retrieve().body(String.class);
        } catch (RestClientException e) {
            return "belum diketahui";
        }
    }
}
