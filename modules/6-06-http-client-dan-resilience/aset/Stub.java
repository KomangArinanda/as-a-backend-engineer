// Payment stub untuk lab. Jalankan: java Stub.java [port]
// Bukan target belajar. Data hanya di memori.
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class Stub {
    record Charge(String id, String orderId, long amount, String key) {}

    static final List<Charge> charges = new ArrayList<>();
    static int calls, active, maxActive, seq;
    static long delayMs;
    static int fail, lose; // sisa request yang digagalkan; -1 = selamanya

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 58662;
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 100);
        server.createContext("/charges", Stub::charge);
        server.createContext("/_admin/", Stub::admin);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("stub siap di port " + port);
    }

    static void charge(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            reply(ex, 405, "{\"error\":\"pakai POST\"}");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String orderId = field(body, "\"orderId\"\\s*:\\s*\"([^\"]*)\"");
        String amount = field(body, "\"amount\"\\s*:\\s*(\\d+)");
        String key = ex.getRequestHeaders().getFirst("Idempotency-Key");
        int status = 200;
        String out;
        long wait;
        synchronized (Stub.class) {
            calls++;
            maxActive = Math.max(maxActive, ++active);
            wait = delayMs;
            if (orderId == null || amount == null) {
                status = 400;
                out = "{\"error\":\"body salah\"}";
            } else if (fail != 0) {
                if (fail > 0) fail--;
                status = 503;
                out = "{\"error\":\"gateway sibuk\"}";
            } else if (amount.equals("13")) {
                status = 422;
                out = "{\"error\":\"saldo tidak cukup\"}";
            } else {
                Charge c = key == null ? null
                        : charges.stream().filter(x -> key.equals(x.key())).findFirst().orElse(null);
                if (c == null) {
                    c = new Charge("ch-" + (++seq), orderId, Long.parseLong(amount), key);
                    charges.add(c);
                }
                out = "{\"chargeId\":\"" + c.id() + "\",\"orderId\":\"" + c.orderId() + "\",\"amount\":" + c.amount() + "}";
                if (c.amount() != Long.parseLong(amount) || !c.orderId().equals(orderId)) {
                    status = 422;
                    out = "{\"error\":\"key sudah dipakai untuk tagihan lain\"}";
                } else if (lose != 0) { // sudah ditagih, jawabannya "hilang"
                    if (lose > 0) lose--;
                    status = 500;
                    out = "{\"error\":\"jawaban hilang\"}";
                }
            }
        }
        System.out.println(LocalTime.now() + " POST order=" + orderId + " key=" + key + " -> " + status);
        try {
            Thread.sleep(wait);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (Stub.class) {
            active--;
        }
        reply(ex, status, out);
    }

    static void admin(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String query = ex.getRequestURI().getQuery();
        String q = query == null ? "" : query;
        String out;
        synchronized (Stub.class) {
            if (path.endsWith("/reset")) {
                charges.clear();
                calls = maxActive = fail = lose = 0;
                delayMs = 0;
                out = "ok";
            } else if (path.endsWith("/set")) {
                String d = field(q, "delayMs=(\\d+)");
                String f = field(q, "fail=(-?\\d+)");
                String l = field(q, "lose=(-?\\d+)");
                if (d != null) delayMs = Long.parseLong(d);
                if (f != null) fail = Integer.parseInt(f);
                if (l != null) lose = Integer.parseInt(l);
                out = "delayMs=" + delayMs + " fail=" + fail + " lose=" + lose;
            } else {
                String order = field(q, "orderId=([^&]+)");
                long n = charges.stream().filter(c -> order == null || order.equals(c.orderId())).count();
                out = "panggilan=" + calls + " tagihan=" + n + " maxSerentak=" + maxActive;
            }
        }
        reply(ex, 200, out);
    }

    static String field(String s, String regex) {
        var m = Pattern.compile(regex).matcher(s);
        return m.find() ? m.group(1) : null;
    }

    static void reply(HttpExchange ex, int status, String body) throws IOException {
        byte[] b = (body + "\n").getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", body.startsWith("{") ? "application/json" : "text/plain");
        try (ex) {
            ex.sendResponseHeaders(status, b.length);
            ex.getResponseBody().write(b);
        } catch (IOException e) {
            System.out.println(LocalTime.now() + " client sudah pergi");
        }
    }
}
