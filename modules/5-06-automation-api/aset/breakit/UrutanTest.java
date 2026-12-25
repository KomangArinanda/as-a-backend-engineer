package lab.idp.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

// Ditulis cepat oleh rekan: tanpa kelas dasar, data tetap, dan bergantung urutan.
@TestMethodOrder(MethodOrderer.MethodName.class)
class UrutanTest {

    static final String BASE = System.getenv("BASE_URL");
    static final HttpClient HTTP = HttpClient.newHttpClient();

    static HttpResponse<String> kirim(String metode, String path, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(BASE + path));
        if (json == null) {
            b.method(metode, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json").method(metode, HttpRequest.BodyPublishers.ofString(json));
        }
        return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void a_buatPelangganDanOrder() throws Exception {
        assertThat(kirim("POST", "/customers", "{\"email\":\"budi@tes.local\",\"nama\":\"Budi\"}").statusCode()).isEqualTo(201);
        assertThat(kirim("POST", "/orders",
                "{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":10000.00}]}").statusCode()).isEqualTo(201);
    }

    @Test
    void b_orderPertamaMasihBaru() throws Exception {
        HttpResponse<String> r = kirim("GET", "/orders/1", null);
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("\"status\":\"BARU\"");
    }
}
