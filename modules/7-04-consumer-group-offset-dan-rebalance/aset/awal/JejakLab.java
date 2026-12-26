package lab.idp.checkout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Alat ukur lab 7-04: mencatat tiap record yang SELESAI diproses ke diproses.txt (tetap ada walau JVM mati),
 * menghitung per thread, dan bisa mematikan JVM tanpa ampun di titik yang kamu tentukan.
 * Bukan kode produksi.
 */
@Component
@RestController
@ConditionalOnProperty("lab.konsumen")
class JejakLab {
    private static final Logger log = LoggerFactory.getLogger(JejakLab.class);
    private final Path berkas = Path.of("diproses.txt"); // di folder kerja (~/labs/spring/7-04)
    private final AtomicInteger total = new AtomicInteger();
    private final Set<String> unik = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<Integer>> perThread = new ConcurrentHashMap<>();
    private volatile long mulaiMs, akhirMs;

    @Value("${lab.proses-ms:0}") long prosesMs;          // lama memproses satu record
    @Value("${lab.crash-setelah:0}") int crashSetelah;   // matikan JVM (halt) pada record ke-N sejak aplikasi nyala, 0 = tidak
    @Value("${lab.crash-titik:sesudah}") String crashTitik; // sebelum = sebelum record dicatat selesai, sesudah = sesudah dicatat
    @Value("${lab.gagal-order:}") String gagalOrder;     // orderId yang selalu melempar exception

    /** Memproses satu record: tunggu, catat, lalu (kalau diminta) mati. */
    void proses(String topik, int partisi, long offset, EventEnvelope e) {
        if (mulaiMs == 0) mulaiMs = System.currentTimeMillis();
        String orderId = String.valueOf(e.payload().get("orderId"));
        int ke = total.get() + 1;
        try {
            if (prosesMs > 0) Thread.sleep(prosesMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        if (orderId.equals(gagalOrder)) throw new IllegalStateException("order gagal diproses: " + orderId);
        if (crashSetelah == ke && crashTitik.equals("sebelum")) mati(ke);
        catat(topik, partisi, offset, orderId);
        if (crashSetelah == ke && crashTitik.equals("sesudah")) mati(ke);
    }

    private void catat(String topik, int partisi, long offset, String orderId) {
        String kunci = topik + "-" + partisi + "@" + offset;
        try {
            Files.writeString(berkas, kunci + " " + orderId + " " + Thread.currentThread().getName() + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        total.incrementAndGet();
        unik.add(kunci);
        perThread.computeIfAbsent(Thread.currentThread().getName().replaceAll(".*#", ""), k -> ConcurrentHashMap.newKeySet()).add(partisi);
        akhirMs = System.currentTimeMillis();
    }

    private void mati(int ke) {
        log.error("LAB: JVM dimatikan paksa pada record ke-{} ({}), tanpa shutdown hook", ke, crashTitik);
        Runtime.getRuntime().halt(137);
    }

    @Value("${lab.ack-awal:false}") boolean ackAwal; // true = acknowledge SEBELUM diproses (percobaan kehilangan)

    boolean ackAwal() {
        return ackAwal;
    }

    @GetMapping("/konsumen")
    String ringkas() {
        return "diproses=" + total + " unik=" + unik.size() + " durasi_ms=" + (mulaiMs == 0 ? 0 : akhirMs - mulaiMs)
                + "\nthread=" + new TreeMap<>(perThread) + "\n";
    }
}
