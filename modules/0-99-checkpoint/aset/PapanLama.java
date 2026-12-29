import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

// Server "sisa kemarin" untuk latihan. Hanya mendengar di 127.0.0.1.
public class PapanLama {
    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(args[0]);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", tukar -> {
            byte[] data = "PAPAN LAMA: pengumuman semester lalu.\n".getBytes(StandardCharsets.UTF_8);
            tukar.sendResponseHeaders(200, data.length);
            tukar.getResponseBody().write(data);
            tukar.close();
        });
        server.start();
        System.out.println("PapanLama menyala.");
    }
}
