package lab.idp.papan.controller;

import jakarta.validation.Valid;
import java.net.URI;
import lab.idp.papan.dto.*;
import lab.idp.papan.service.PengumumanService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pengumuman")
public class PengumumanController {

    private final PengumumanService service;

    public PengumumanController(PengumumanService service) {
        this.service = service;
    }

    @GetMapping
    public HalamanResponse daftar(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  @RequestParam(required = false) String kategori,
                                  @RequestParam(defaultValue = "terbaru") String urut) {
        return service.daftar(page, size, kategori, urut);
    }

    @GetMapping("/feed")
    public FeedResponse feed(@RequestParam(required = false) String cursor,
                             @RequestParam(defaultValue = "10") int size) {
        return service.feed(cursor, size);
    }

    @GetMapping("/{id}")
    public PengumumanResponse satu(@PathVariable long id) {
        return service.satu(id);
    }

    @PostMapping
    public ResponseEntity<PengumumanResponse> buat(@Valid @RequestBody PengumumanRequest request) {
        PengumumanResponse hasil = service.buat(request);
        return ResponseEntity.created(URI.create("/api/pengumuman/" + hasil.id())).body(hasil);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> hapus(@PathVariable long id) {
        service.hapus(id);
        return ResponseEntity.noContent().build();
    }
}
