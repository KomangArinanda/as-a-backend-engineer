import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Klien lab. Pakai: java Klien.java pantau|gema|banyak|uji ... */
public class Klien {
    static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3)).build();
    static final String G = "http://127.0.0.1:58843";
    static final String WS = "ws://127.0.0.1:58843";

    public static void main(String[] a) throws Exception {
        switch (a.length == 0 ? "" : a[0]) {
            case "pantau" -> pantau(a[1], Integer.parseInt(a[2]));
            case "gema" -> gema(a[1], a[2]);
            case "banyak" -> banyak();
            case "uji" -> uji();
            default -> System.out.println("pakai: pantau <url> <detik> | gema <ws-url> <pesan> | banyak | uji");
        }
        System.exit(0);
    }

    /** Satu koneksi SSE; baris yang diterima masuk antrean, "<putus>" saat koneksi berakhir. */
    static class Sse implements AutoCloseable {
        final BlockingQueue<String> baris = new LinkedBlockingQueue<>();
        volatile String tipe = "";
        volatile InputStream isi;

        Sse(String url, String lastId) {
            var req = HttpRequest.newBuilder(URI.create(url)).header("Accept", "text/event-stream");
            if (lastId != null) req.header("Last-Event-ID", lastId);
            var siap = new CountDownLatch(1);
            Thread.ofVirtual().start(() -> {
                try {
                    var res = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofInputStream());
                    tipe = res.headers().firstValue("content-type").orElse("");
                    isi = res.body();
                    siap.countDown();
                    var r = new BufferedReader(new InputStreamReader(isi, StandardCharsets.UTF_8));
                    for (String s; (s = r.readLine()) != null; ) baris.add(s);
                } catch (Exception e) {
                    // koneksi terputus
                }
                baris.add("<putus>");
                siap.countDown();
            });
            // bila proxy menahan header, jangan menunggu selamanya
            try { siap.await(2, TimeUnit.SECONDS); } catch (InterruptedException e) { throw new RuntimeException(e); }
        }

        /** Baris pertama yang memuat teks, atau null bila tidak datang dalam batas waktu. */
        String tunggu(String teks, long ms) throws InterruptedException {
            long batas = System.currentTimeMillis() + ms;
            while (true) {
                String s = baris.poll(Math.max(1, batas - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                if (s == null) return null;
                if (s.contains(teks)) return s;
                if (s.equals("<putus>")) return null;
            }
        }

        @Override
        public void close() {
            try { if (isi != null) isi.close(); } catch (IOException e) { /* sudah tertutup */ }
        }
    }

    static class Ws implements WebSocket.Listener {
        final BlockingQueue<String> pesan = new LinkedBlockingQueue<>();
        volatile boolean terbuka = true;
        volatile int ping;
        final StringBuilder sisa = new StringBuilder();
        WebSocket ws;

        static Ws buka(String url, String origin) {
            var w = new Ws();
            var b = HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(3));
            if (origin != null) b.header("Origin", origin);
            try {
                w.ws = b.buildAsync(URI.create(url), w).get(5, TimeUnit.SECONDS);
            } catch (Exception e) {
                w.terbuka = false;
            }
            return w;
        }

        public CompletionStage<?> onText(WebSocket s, CharSequence data, boolean akhir) {
            sisa.append(data);
            if (akhir) { pesan.add(sisa.toString()); sisa.setLength(0); }
            s.request(1);
            return null;
        }

        public CompletionStage<?> onPing(WebSocket s, ByteBuffer data) {
            ping++; // balasan pong dikirim otomatis oleh JDK
            s.request(1);
            return null;
        }

        public CompletionStage<?> onClose(WebSocket s, int kode, String alasan) {
            terbuka = false;
            return null;
        }

        public void onError(WebSocket s, Throwable e) { terbuka = false; }

        void kirim(String teks) {
            if (terbuka) ws.sendText(teks, true).exceptionally(e -> null);
        }

        boolean terima(String teks, long ms) throws InterruptedException {
            long batas = System.currentTimeMillis() + ms;
            while (true) {
                String s = pesan.poll(Math.max(1, batas - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                if (s == null) return false;
                if (s.contains(teks)) return true;
            }
        }
    }

    static String ubah(int pesanan, String status) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(G + "/api/pesanan/" + pesanan + "/status?s=" + status))
                .timeout(Duration.ofSeconds(5)).POST(HttpRequest.BodyPublishers.noBody()).build();
        return HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body().replaceAll("\\D", "");
    }

    static void pantau(String url, int detik) throws Exception {
        long mulai = System.currentTimeMillis(), akhir = mulai + detik * 1000L;
        String lastId = null;
        while (System.currentTimeMillis() < akhir) {
            try (var s = new Sse(url, lastId)) {
                while (System.currentTimeMillis() < akhir) {
                    String b = s.baris.poll(Math.max(1, akhir - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                    if (b == null || b.isEmpty()) continue;
                    System.out.printf(Locale.ROOT, "t=+%.1fs %s%n", (System.currentTimeMillis() - mulai) / 1000.0, b);
                    if (b.startsWith("id:")) lastId = b.substring(3).trim();
                    if (b.equals("<putus>")) break;
                }
            }
            if (System.currentTimeMillis() < akhir) Thread.sleep(1000);
        }
    }

    static void gema(String url, String teks) throws Exception {
        var w = Ws.buka(url, null);
        if (!w.terbuka) { System.out.println("handshake gagal"); return; }
        w.kirim(teks);
        System.out.println(w.pesan.poll(3, TimeUnit.SECONDS));
    }

    static void banyak() throws Exception {
        var sse = new ArrayList<Sse>();
        var ws = new ArrayList<Ws>();
        for (int i = 0; i < 6; i++) {
            sse.add(new Sse(G + "/api/pesanan/7/alir", null));
        }
        for (int i = 0; i < 6; i++) {
            ws.add(Ws.buka(WS + "/ws/chat", null));
        }
        Thread.sleep(1000);
        String tanda = "T" + System.currentTimeMillis();
        ubah(7, tanda);
        ws.getFirst().kirim(tanda);
        Thread.sleep(2000);
        int s = 0, w = 0;
        for (var x : sse) if (x.tunggu(tanda, 100) != null) s++;
        for (var x : ws) if (x.terima(tanda, 100)) w++;
        System.out.println("sse  diterima=" + s + "/6");
        System.out.println("chat diterima=" + w + "/6");
    }

    static String ya(boolean b) { return b ? "ya" : "tidak"; }

    static void uji() throws Exception {
        String url = G + "/api/pesanan/1/alir";
        long n = System.currentTimeMillis();

        var a = new Sse(url, null);
        Thread.sleep(500);
        String idA = ubah(1, "A" + n);
        boolean segera = a.tunggu("A" + n, 1500) != null;
        System.out.println("sse        tipe=" + (a.tipe.startsWith("text/event-stream") ? "ok" : "salah")
                + " segera=" + ya(segera));
        a.close();

        ubah(1, "B" + n);
        var semua = new ArrayList<String>();
        try (var b = new Sse(url, idA)) {
            long batas = System.currentTimeMillis() + 1500;
            while (System.currentTimeMillis() < batas) {
                String s = b.baris.poll(100, TimeUnit.MILLISECONDS);
                if (s != null) semua.add(s);
            }
        }
        String teks = String.join("\n", semua);
        System.out.println("resume     ulang=" + ya(teks.contains("B" + n) && !teks.contains("A" + n)));

        var sse = new Sse(url, null);
        var x = Ws.buka(WS + "/ws/chat", null);
        var y = Ws.buka(WS + "/ws/chat", null);
        Thread.sleep(500);
        x.kirim("halo" + n);
        boolean siaran = x.terima("halo" + n, 1500) & y.terima("halo" + n, 1500);
        sse.baris.clear();
        Thread.sleep(20000); // lebih lama dari proxy_read_timeout
        boolean detak = sse.baris.stream().anyMatch(s -> s.startsWith(":"));
        System.out.println("heartbeat  sse=" + ya(detak) + " ws=" + ya(x.ping > 0));
        ubah(1, "C" + n);
        x.kirim("lagi" + n);
        boolean sseHidup = sse.tunggu("C" + n, 1500) != null;
        boolean wsHidup = y.terima("lagi" + n, 1500);
        System.out.println("diam       sse=" + (sseHidup ? "terbuka" : "putus")
                + " ws=" + (wsHidup ? "terbuka" : "putus"));
        System.out.println("chat       siaran=" + ya(siaran));

        var sendiri = Ws.buka(WS + "/ws/chat", G);
        var asing = Ws.buka(WS + "/ws/chat", "http://asing.example");
        System.out.println("origin     sendiri=" + (sendiri.terbuka ? "diterima" : "ditolak")
                + " asing=" + (!sendiri.terbuka ? "belum-diuji" : asing.terbuka ? "diterima" : "ditolak"));
        sse.close();
    }
}
