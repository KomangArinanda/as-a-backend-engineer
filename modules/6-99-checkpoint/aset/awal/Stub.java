import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Payment gateway tiruan. Argumen: port (bawaan 58692). */
public class Stub {
    static volatile long delayMs = 0;
    static final AtomicInteger panggilan = new AtomicInteger();

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 58692;
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/charge", x -> {
            panggilan.incrementAndGet();
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            jawab(x, "ok");
        });
        server.createContext("/_admin/set", x -> {
            delayMs = Long.parseLong(x.getRequestURI().getQuery().replace("delayMs=", ""));
            jawab(x, "delayMs=" + delayMs);
        });
        server.createContext("/_admin/stats", x -> jawab(x, "panggilan=" + panggilan.get()));
        server.start();
    }

    static void jawab(HttpExchange x, String isi) throws IOException {
        byte[] b = (isi + "\n").getBytes();
        x.sendResponseHeaders(200, b.length);
        try (var out = x.getResponseBody()) {
            out.write(b);
        }
    }
}
