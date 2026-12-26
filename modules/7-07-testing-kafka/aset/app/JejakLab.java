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
 * Alat ukur lab 7-06 (turunan JejakLab 7-05). Tambahan: kolom waktu (epoch ms) di diproses.txt, daftar order gagal,
 * dan kegagalan sementara (lab.gagal-sampai). Dua titik:
 * dalamTransaksi: dipanggil DI DALAM transaksi, setelah efek bisnis ditulis dan sebelum commit.
 * setelahCommit: dipanggil sesudah transaksi commit dan sebelum ack. Mencatat pengiriman ke diproses.txt.
 * Mati paksa: lab.crash-setelah=N pada record ke-N sejak aplikasi nyala, lab.crash-titik=sebelum (sebelum commit)
 * atau sesudah (sesudah commit, sebelum ack). Bukan kode produksi.
 */
@Component
@RestController
@ConditionalOnProperty("lab.konsumen")
class JejakLab {
    private static final Logger log = LoggerFactory.getLogger(JejakLab.class);
    private final Path berkas = Path.of("diproses.txt"); // di folder kerja (~/labs/spring/7-06)
    private final AtomicInteger total = new AtomicInteger();
    private final Set<String> unik = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<Integer>> perThread = new ConcurrentHashMap<>();
    private volatile long mulaiMs, akhirMs;

    @Value("${lab.proses-ms:0}") long prosesMs;          // lama memproses satu record (di dalam transaksi)
    @Value("${lab.crash-setelah:0}") int crashSetelah;   // matikan JVM (halt) pada record ke-N sejak aplikasi nyala, 0 = tidak
    @Value("${lab.crash-titik:sesudah}") String crashTitik; // sebelum = sebelum commit, sesudah = sesudah commit sebelum ack
    @Value("${lab.gagal-order:}") String gagalOrder;     // orderId (pisahkan dengan koma) yang melempar exception di dalam transaksi
    @Value("${lab.gagal-sampai:0}") int gagalSampai;     // 0 = gagal selamanya, N = hanya N percobaan pertama per order yang gagal
    @Value("${lab.gagal-jenis:sementara}") String gagalJenis; // sementara = IllegalStateException, permanen = DataTidakValidException
    private final Map<String, AtomicInteger> percobaan = new ConcurrentHashMap<>();

    void dalamTransaksi(EventEnvelope e) {
        if (mulaiMs == 0) mulaiMs = System.currentTimeMillis();
        String orderId = String.valueOf(e.payload().get("orderId"));
        try {
            if (prosesMs > 0) Thread.sleep(prosesMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        if (Set.of(gagalOrder.split(",")).contains(orderId)
                && (gagalSampai == 0 || percobaan.computeIfAbsent(orderId, k -> new AtomicInteger()).incrementAndGet() <= gagalSampai)) {
            if (gagalJenis.equals("permanen")) throw new DataTidakValidException("data order tidak valid: " + orderId);
            throw new IllegalStateException("order gagal diproses: " + orderId);
        }
        if (crashSetelah == total.get() + 1 && crashTitik.equals("sebelum")) mati(crashSetelah);
    }

    void setelahCommit(String topik, int partisi, long offset, EventEnvelope e) {
        String kunci = topik + "-" + partisi + "@" + offset;
        try {
            Files.writeString(berkas, kunci + " " + e.payload().get("orderId") + " " + Thread.currentThread().getName() + " " + System.currentTimeMillis() + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        int ke = total.incrementAndGet();
        unik.add(kunci);
        perThread.computeIfAbsent(Thread.currentThread().getName().replaceAll(".*#", ""), k -> ConcurrentHashMap.newKeySet()).add(partisi);
        akhirMs = System.currentTimeMillis();
        if (crashSetelah == ke && crashTitik.equals("sesudah")) mati(ke);
    }

    private void mati(int ke) {
        log.error("LAB: JVM dimatikan paksa pada record ke-{} ({}), tanpa shutdown hook", ke, crashTitik);
        Runtime.getRuntime().halt(137);
    }

    @GetMapping("/konsumen")
    String ringkas() {
        return "diproses=" + total + " unik=" + unik.size() + " durasi_ms=" + (mulaiMs == 0 ? 0 : akhirMs - mulaiMs)
                + "\nthread=" + new TreeMap<>(perThread) + "\n";
    }
}
