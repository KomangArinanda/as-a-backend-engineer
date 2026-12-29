package lab.idp.toko;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

@RestController
public class PesananController {
    private final PesananStore store;
    private final Penyiar penyiar;
    private final AtomicLong idTerakhir = new AtomicLong();
    private final Map<Long, List<Runnable>> menunggu = new ConcurrentHashMap<>();

    public PesananController(PesananStore store, Penyiar penyiar) {
        this.store = store;
        this.penyiar = penyiar;
        store.amati(k -> menunggu.getOrDefault(k.pesanan(), List.of()).forEach(Runnable::run));
    }

    @PostMapping("/api/pesanan/{id}/status")
    public Map<String, Long> ubah(@PathVariable long id, @RequestParam("s") String status) {
        long baru = idTerakhir.updateAndGet(lama -> Math.max(lama + 1, System.currentTimeMillis()));
        penyiar.siarkan("pesanan", id + "|" + baru + "|" + status);
        return Map.of("id", baru);
    }

    // polling biasa: jawab keadaan sekarang, langsung
    @GetMapping("/api/pesanan/{id}")
    public PesananStore.Kejadian lihat(@PathVariable long id) {
        return store.terakhir(id).orElse(new PesananStore.Kejadian(id, 0, "MENUNGGU"));
    }

    // long polling: tahan request sampai ada status baru, atau 8 detik lalu 204
    @GetMapping("/api/pesanan/{id}/tunggu")
    public DeferredResult<ResponseEntity<PesananStore.Kejadian>> tunggu(@PathVariable long id,
            @RequestParam(value = "sesudah", defaultValue = "0") long sesudah) {
        var hasil = new DeferredResult<ResponseEntity<PesananStore.Kejadian>>(8000L,
                ResponseEntity.noContent().build());
        Runnable periksa = () -> store.sesudah(id, sesudah).stream().findFirst()
                .ifPresent(k -> hasil.setResult(ResponseEntity.ok(k)));
        var daftar = menunggu.computeIfAbsent(id, p -> new CopyOnWriteArrayList<>());
        daftar.add(periksa);
        hasil.onCompletion(() -> daftar.remove(periksa));
        periksa.run();
        return hasil;
    }
}
