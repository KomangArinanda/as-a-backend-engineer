package lab.idp.checkout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProduserController {
    private final KafkaTemplate<String, EventEnvelope> kafka;

    ProduserController(KafkaTemplate<String, EventEnvelope> kafka) {
        this.kafka = kafka;
    }

    /**
     * Kirim N event OrderCreated, key = orderId. Menunggu semua selesai, lalu melaporkan berapa yang
     * sukses dan gagal menurut callback producer, plus waktu dan latensi per record (send sampai callback).
     * jeda = milidetik antar send. padding = jumlah karakter tambahan di payload (untuk uji kompresi).
     */
    @PostMapping("/kirim")
    String kirim(@RequestParam String topik, @RequestParam(defaultValue = "1000") int jumlah,
                 @RequestParam(defaultValue = "1") int versi, @RequestParam(defaultValue = "0") int jeda,
                 @RequestParam(defaultValue = "0") int padding) throws InterruptedException {
        AtomicInteger ok = new AtomicInteger(), gagal = new AtomicInteger();
        Map<String, Integer> galat = new ConcurrentHashMap<>();
        List<Long> latensi = Collections.synchronizedList(new ArrayList<>());
        List<CompletableFuture<?>> semua = new ArrayList<>();
        long mulai = System.nanoTime();
        for (OrderCreatedEvent e : TrafikLab.buat(jumlah)) {
            EventEnvelope amplop = EventEnvelope.orderCreated(e, versi);
            if (padding > 0) amplop.payload().put("catatan", "x".repeat(padding));
            long t0 = System.nanoTime();
            CompletableFuture<?> f;
            try {
                f = kafka.send(topik, e.orderId(), amplop);
            } catch (RuntimeException ex) { // send() sendiri bisa melempar: serializer salah, metadata tidak ada selama max.block.ms
                f = CompletableFuture.failedFuture(ex);
            }
            semua.add(f.whenComplete((r, ex) -> {
                latensi.add((System.nanoTime() - t0) / 1_000);
                if (ex == null) {
                    ok.incrementAndGet();
                } else {
                    gagal.incrementAndGet();
                    Throwable akar = ex.getCause() != null ? ex.getCause() : ex;
                    galat.merge(akar.getClass().getSimpleName(), 1, Integer::sum);
                }
            }));
            if (jeda > 0) Thread.sleep(jeda);
        }
        try {
            CompletableFuture.allOf(semua.toArray(new CompletableFuture[0])).join();
        } catch (RuntimeException ignored) { // kegagalan sudah dihitung di callback
        }
        long totalMs = (System.nanoTime() - mulai) / 1_000_000;
        List<Long> urut = new ArrayList<>(latensi);
        Collections.sort(urut);
        long p50 = urut.isEmpty() ? 0 : urut.get(urut.size() / 2) / 1_000;
        long p95 = urut.isEmpty() ? 0 : urut.get((int) (urut.size() * 0.95)) / 1_000;
        long maks = urut.isEmpty() ? 0 : urut.get(urut.size() - 1) / 1_000;
        return "topik=" + topik + " versi=" + versi + " dikirim=" + jumlah + " ok=" + ok + " gagal=" + gagal + " galat=" + galat
                + "\ntotal_ms=" + totalMs + " latensi_p50_ms=" + p50 + " latensi_p95_ms=" + p95 + " latensi_maks_ms=" + maks
                + "\n" + metrik("batch-size-avg") + " " + metrik("records-per-request-avg") + " " + metrik("compression-rate-avg") + "\n";
    }

    /**
     * Kirim tiap order sebanyak `salinan` kali dengan eventId yang SAMA (eventId diturunkan dari orderId).
     * Salinan ke-i dikirim ke partisi i modulo jumlah partisi, jadi salinan bisa mendarat di partisi berbeda.
     * Meniru duplikat dari producer (retry, replay, dua pemanggil). Alat uji, bukan pola produksi.
     */
    @PostMapping("/kirim-ganda")
    String kirimGanda(@RequestParam String topik, @RequestParam(defaultValue = "1") int jumlah,
                      @RequestParam(defaultValue = "2") int salinan) {
        int partisi = kafka.partitionsFor(topik).size();
        List<CompletableFuture<?>> semua = new ArrayList<>();
        for (OrderCreatedEvent e : TrafikLab.buat(jumlah)) {
            EventEnvelope amplop = EventEnvelope.orderCreated(e, 1);
            for (int i = 0; i < salinan; i++) semua.add(kafka.send(topik, i % partisi, e.orderId(), amplop));
        }
        CompletableFuture.allOf(semua.toArray(new CompletableFuture[0])).join();
        return "topik=" + topik + " order=" + jumlah + " salinan=" + salinan + " dikirim=" + semua.size() + "\n";
    }

    /** Satu metrik producer (rata-rata sejak aplikasi nyala). */
    private String metrik(String nama) {
        return kafka.metrics().entrySet().stream()
                .filter(m -> m.getKey().name().equals(nama) && m.getKey().group().equals("producer-metrics"))
                .map(m -> nama.replace("-", "_") + "=" + String.format("%.2f", ((Number) m.getValue().metricValue()).doubleValue()))
                .findFirst().orElse(nama + "=?");
    }
}
