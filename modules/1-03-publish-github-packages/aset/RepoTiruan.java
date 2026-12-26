// Repository Maven tiruan untuk latihan. Hanya mendengarkan di localhost.
// Jalankan: java -Xmx64m RepoTiruan.java   (berhenti: Ctrl+C)
// Data: ~/labs/repo-tiruan/data, token: ~/labs/repo-tiruan/token
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

public class RepoTiruan {
    static Path data;
    static String token;

    public static void main(String[] args) throws IOException {
        Path home = Path.of(System.getProperty("user.home"), "labs", "repo-tiruan");
        data = home.resolve("data");
        Files.createDirectories(data);
        Path tokenFile = home.resolve("token");
        if (!Files.exists(tokenFile)) {
            byte[] acak = new byte[16];
            new SecureRandom().nextBytes(acak);
            Files.createFile(tokenFile,
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            Files.writeString(tokenFile, HexFormat.of().formatHex(acak) + "\n");
        }
        token = Files.readString(tokenFile).strip();
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 18103;
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", RepoTiruan::layani);
        server.start();
        System.out.println("Repository tiruan di http://localhost:" + port + "  data: " + data);
        System.out.println("Token ada di " + tokenFile + " (jangan dicetak ke layar)");
    }

    static void layani(HttpExchange x) throws IOException {
        try (x) {
            String path = x.getRequestURI().getPath().substring(1);
            Path file = data.resolve(path).normalize();
            byte[] body = x.getRequestBody().readAllBytes();
            String method = x.getRequestMethod();
            if (!kenal(x.getRequestHeaders().getFirst("Authorization"))) {
                x.getResponseHeaders().add("WWW-Authenticate", "Basic realm=\"latihan\"");
                jawab(x, 401, null);
            } else if (!file.startsWith(data) || file.equals(data)) {
                jawab(x, 400, null);
            } else if (method.equals("PUT")) {
                // Release tidak boleh ditimpa. Metadata dan SNAPSHOT boleh.
                if (Files.exists(file) && !path.contains("maven-metadata") && !path.contains("-SNAPSHOT/")) {
                    jawab(x, 409, null);
                } else {
                    Files.createDirectories(file.getParent());
                    Files.write(file, body);
                    jawab(x, 201, null);
                }
            } else if (Files.isRegularFile(file)) {
                jawab(x, 200, Files.readAllBytes(file));
            } else {
                jawab(x, 404, null);
            }
        }
    }

    static boolean kenal(String header) {
        if (header == null || !header.startsWith("Basic ")) return false;
        String isi = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
        int i = isi.indexOf(':');
        return i > 0 && isi.substring(i + 1).equals(token);
    }

    static void jawab(HttpExchange x, int status, byte[] isi) throws IOException {
        System.out.println(x.getRequestMethod() + " " + x.getRequestURI().getPath() + " -> " + status);
        boolean kirim = isi != null && !x.getRequestMethod().equals("HEAD");
        x.sendResponseHeaders(status, kirim ? isi.length : -1);
        if (kirim) x.getResponseBody().write(isi);
    }
}
