package lab.idp.pinjam.controller;

import java.net.URI;
import java.util.List;

import lab.idp.pinjam.dto.BukuRequest;
import lab.idp.pinjam.dto.BukuResponse;
import lab.idp.pinjam.service.BukuService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/buku")
public class BukuController {
    private final BukuService service;

    public BukuController(BukuService service) {
        this.service = service;
    }

    @GetMapping
    public List<BukuResponse> semua() {
        return service.semua();
    }

    @GetMapping("/{id}")
    public BukuResponse satu(@PathVariable Long id) {
        return service.satu(id);
    }

    @PostMapping
    public ResponseEntity<BukuResponse> buat(@RequestBody BukuRequest request) {
        BukuResponse buku = service.buat(request);
        return ResponseEntity.created(URI.create("/api/buku/" + buku.id())).body(buku);
    }

    // TODO Tahap 2: endpoint untuk mengubah buku

    // TODO Tahap 2: endpoint untuk menghapus buku
}
