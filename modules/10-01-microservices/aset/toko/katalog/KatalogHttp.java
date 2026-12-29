package lab.idp.toko.katalog;

import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Versi terpisah: katalog adalah service lain yang dipanggil lewat HTTP. */
@Component
@ConditionalOnProperty(name = "katalog.mode", havingValue = "http")
class KatalogHttp implements KatalogApi {
    private final RestClient http;

    KatalogHttp(@Value("${katalog.url}") String url,
                @Value("${katalog.connect-timeout}") Duration connect,
                @Value("${katalog.read-timeout}") Duration read) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connect);
        factory.setReadTimeout(read);
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Override
    public Produk produk(long id) {
        // TODO 1: GET /api/produk/{id} ke service katalog, kembalikan sebagai Produk
        return panggil(() -> {
            throw new UnsupportedOperationException("TODO 1 belum diisi");
        });
    }

    @Override
    public void kurangiStok(long id, int jumlah) {
        // TODO 2: POST /api/produk/{id}/kurangi?jumlah=... ke service katalog
        panggil(() -> {
            throw new UnsupportedOperationException("TODO 2 belum diisi");
        });
    }

    /** Sudah lengkap: menerjemahkan kegagalan menjadi jawaban yang jelas. */
    private <T> T panggil(Supplier<T> aksi) {
        try {
            return aksi.get();
        } catch (HttpClientErrorException e) {
            throw new KatalogException(e.getStatusCode().value(), "ditolak oleh katalog");
        } catch (RestClientException e) {
            throw new KatalogException(503, "katalog tidak bisa dihubungi");
        }
    }
}
