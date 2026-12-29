import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

// Buku tamu kecil. Tidak memakai library tambahan.
public class App {
    static final String NAMA = env("NAMA_APP", "Buku Tamu");
    static final Path BERKAS = Path.of(env("BERKAS_DATA", "/data/catatan.txt"));
    static final String REDIS = env("REDIS_HOST", "");

    static String env(String kunci, String bawaan) {
        String nilai = System.getenv(kunci);
        return nilai == null || nilai.isBlank() ? bawaan : nilai;
    }

    public static void main(String[] args) throws IOException {
        String alamat = env("ALAMAT", "0.0.0.0");
        int port = Integer.parseInt(env("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(alamat, port), 0);
        server.createContext("/", t -> balas(t, 200, "Halo dari " + NAMA + "\n"));
        server.createContext("/catat", t -> {
            try {
                String isi = new String(t.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).strip();
                if (!t.getRequestMethod().equals("POST") || isi.isEmpty()) {
                    balas(t, 400, "Kirim dengan POST dan isi yang tidak kosong\n");
                    return;
                }
                simpan(isi.replace('\n', ' '));
                balas(t, 200, "Tersimpan: " + isi + "\n");
            } catch (IOException e) {
                gagal(t, e);
            }
        });
        server.createContext("/catatan", t -> {
            try {
                List<String> semua = baca();
                balas(t, 200, semua.isEmpty() ? "(belum ada catatan)\n" : String.join("\n", semua) + "\n");
            } catch (IOException e) {
                gagal(t, e);
            }
        });
        server.start();
        System.out.println(NAMA + " mendengarkan di " + alamat + ":" + port
                + ", menyimpan ke " + (REDIS.isEmpty() ? BERKAS : "Redis di " + REDIS));
    }

    static void balas(HttpExchange t, int status, String teks) throws IOException {
        byte[] isi = teks.getBytes(StandardCharsets.UTF_8);
        t.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        t.sendResponseHeaders(status, isi.length);
        try (OutputStream keluar = t.getResponseBody()) {
            keluar.write(isi);
        }
    }

    static void gagal(HttpExchange t, IOException e) throws IOException {
        System.out.println("Gagal: " + e);
        balas(t, 500, "Gagal: " + e + "\n");
    }

    static void simpan(String isi) throws IOException {
        if (!REDIS.isEmpty()) {
            redis("RPUSH", "catatan", isi);
            return;
        }
        Files.createDirectories(BERKAS.toAbsolutePath().getParent());
        Files.writeString(BERKAS, isi + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    static List<String> baca() throws IOException {
        if (!REDIS.isEmpty()) {
            return redis("LRANGE", "catatan", "0", "-1");
        }
        return Files.exists(BERKAS) ? Files.readAllLines(BERKAS) : List.of();
    }

    // Bicara dengan Redis lewat socket biasa (protokol teks RESP).
    static List<String> redis(String... bagian) throws IOException {
        try (Socket s = new Socket(REDIS, 6379)) {
            StringBuilder perintah = new StringBuilder("*" + bagian.length + "\r\n");
            for (String b : bagian) {
                perintah.append("$").append(b.getBytes(StandardCharsets.UTF_8).length)
                        .append("\r\n").append(b).append("\r\n");
            }
            s.getOutputStream().write(perintah.toString().getBytes(StandardCharsets.UTF_8));
            InputStream masuk = new BufferedInputStream(s.getInputStream());
            String awal = baris(masuk);
            if (awal.startsWith("-")) {
                throw new IOException("Redis menolak: " + awal);
            }
            List<String> hasil = new ArrayList<>();
            if (awal.startsWith("*")) {
                for (int i = 0; i < Integer.parseInt(awal.substring(1)); i++) {
                    int panjang = Integer.parseInt(baris(masuk).substring(1));
                    hasil.add(new String(masuk.readNBytes(panjang), StandardCharsets.UTF_8));
                    baris(masuk);
                }
            }
            return hasil;
        }
    }

    static String baris(InputStream masuk) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (int c = masuk.read(); c != '\n'; c = masuk.read()) {
            if (c == -1) {
                throw new IOException("Sambungan ke Redis terputus");
            }
            if (c != '\r') {
                b.write(c);
            }
        }
        return b.toString(StandardCharsets.UTF_8);
    }
}
