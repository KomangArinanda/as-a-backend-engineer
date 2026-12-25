package lab.idp.api;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

abstract class ApiTestBase {

    static final String BASE = wajib("BASE_URL");
    static final String WM = wajib("WM_URL");

    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    static final JsonMapper JSON = new JsonMapper();

    static {
        pastikanBolehDitembak(BASE);
        pastikanBolehDitembak(WM);
    }

    record Respons(int status, JsonNode body) {
    }

    static String wajib(String nama) {
        String v = System.getenv(nama);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("variabel lingkungan " + nama + " wajib diisi");
        }
        return v;
    }

    /** Penjaga: hanya host lokal, kecuali host itu ditulis eksplisit di HOST_DIIZINKAN. */
    static void pastikanBolehDitembak(String url) {
        String host = URI.create(url).getHost();
        Set<String> lokal = Set.of("localhost", "127.0.0.1", "::1");
        String izin = System.getenv().getOrDefault("HOST_DIIZINKAN", "");
        if (!lokal.contains(host) && !List.of(izin.split(",")).contains(host)) {
            throw new IllegalStateException("menolak menembak host non-lokal: " + host);
        }
    }

    static Respons kirim(String metode, String base, String path, String json) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(10));
            if (json == null) {
                b.method(metode, HttpRequest.BodyPublishers.noBody());
            } else {
                b.header("Content-Type", "application/json").method(metode, HttpRequest.BodyPublishers.ofString(json));
            }
            HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Respons(r.statusCode(), r.body().isBlank() ? null : JSON.readTree(r.body()));
        } catch (IOException e) {
            throw new IllegalStateException("gagal memanggil " + base + path, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    static Respons get(String path) {
        return kirim("GET", BASE, path, null);
    }

    static Respons post(String path, String json) {
        return kirim("POST", BASE, path, json);
    }

    static String unik() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /** Tiap tes membuat pelanggannya sendiri, dengan email unik. */
    static long buatPelanggan() {
        Respons r = post("/customers", "{\"email\":\"" + unik() + "@tes.local\",\"nama\":\"Tes\"}");
        if (r.status() != 201) {
            throw new IllegalStateException("gagal membuat pelanggan: " + r.status());
        }
        return r.body().path("id").asLong();
    }

    static String bodyOrder(long pelangganId, BigDecimal harga) {
        return "{\"customerId\":" + pelangganId + ",\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":" + harga + "}]}";
    }

    /** Harga unik per tes, supaya stub gateway untuk satu tes tidak mengenai tes lain. */
    static BigDecimal hargaUnik() {
        return BigDecimal.valueOf(100_000 + (long) (Math.random() * 900_000), 2).add(BigDecimal.valueOf(1000));
    }

    /** Stub gateway yang hanya cocok untuk jumlah tagihan tertentu. Mengembalikan id stub. */
    static String stubGateway(BigDecimal jumlah, String responJson) {
        String stub = "{\"priority\":1,\"request\":{\"method\":\"POST\",\"url\":\"/payments\","
                + "\"bodyPatterns\":[{\"matchesJsonPath\":\"$[?(@.amount == " + jumlah + ")]\"}]},\"response\":" + responJson + "}";
        return kirim("POST", WM, "/__admin/mappings", stub).body().path("id").asString();
    }

    static void hapusStub(String id) {
        kirim("DELETE", WM, "/__admin/mappings/" + id, null);
    }

    static int jumlahPanggilanGateway(BigDecimal jumlah) {
        String q = "{\"method\":\"POST\",\"url\":\"/payments\",\"bodyPatterns\":[{\"matchesJsonPath\":\"$[?(@.amount == " + jumlah + ")]\"}]}";
        return kirim("POST", WM, "/__admin/requests/count", q).body().path("count").asInt();
    }
}
