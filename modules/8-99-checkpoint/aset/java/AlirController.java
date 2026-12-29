package lab.idp.toko;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Layar pelacakan: status pesanan dikirim ke client lewat SSE. */
@RestController
class AlirController {
    private final Data data;
    private final Map<Long, List<SseEmitter>> pendengar = new ConcurrentHashMap<>();

    AlirController(Data data, Penyiar penyiar) {
        this.data = data;
        penyiar.dengarkan("status", this::teruskan);
    }

    @GetMapping("/api/pesanan/{id}/alir")
    SseEmitter alir(@PathVariable long id,
            @RequestHeader(value = "Authorization", required = false) String kunci) {
        String nama = Pengguna.dari(kunci);
        var pesanan = data.cari(id)
                .filter(p -> p.pemilik().equals(nama))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var emitter = new SseEmitter(0L);
        var daftar = pendengar.computeIfAbsent(id, i -> new CopyOnWriteArrayList<>());
        daftar.add(emitter);
        emitter.onCompletion(() -> daftar.remove(emitter));
        emitter.onError(e -> daftar.remove(emitter));
        kirim(emitter, SseEmitter.event().name("status").data(pesanan.status()));
        return emitter;
    }

    private void teruskan(String kabar) {
        String[] bagian = kabar.split(" ", 2);
        pendengar.getOrDefault(Long.parseLong(bagian[0]), List.of())
                .forEach(e -> kirim(e, SseEmitter.event().name("status").data(bagian[1])));
    }

    @Scheduled(fixedRate = 10_000)
    void detak() {
        pendengar.values().forEach(d -> d.forEach(e -> kirim(e, SseEmitter.event().comment("detak"))));
    }

    private void kirim(SseEmitter emitter, SseEmitter.SseEventBuilder isi) {
        try {
            emitter.send(isi);
        } catch (IOException | IllegalStateException e) {
            pendengar.values().forEach(d -> d.remove(emitter));
        }
    }
}
