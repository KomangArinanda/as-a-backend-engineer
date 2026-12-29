package lab.idp.pinjam.controller;

import java.net.URI;
import java.util.List;

import lab.idp.pinjam.dto.PeminjamanResponse;
import lab.idp.pinjam.dto.PinjamRequest;
import lab.idp.pinjam.service.PeminjamanService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/peminjaman")
public class PeminjamanController {
    private final PeminjamanService service;

    public PeminjamanController(PeminjamanService service) {
        this.service = service;
    }

    @GetMapping
    public List<PeminjamanResponse> semua() {
        return service.semua();
    }

    @PostMapping
    public ResponseEntity<PeminjamanResponse> pinjam(@RequestBody PinjamRequest request) {
        PeminjamanResponse p = service.pinjam(request);
        return ResponseEntity.created(URI.create("/api/peminjaman/" + p.id())).body(p);
    }

    @PutMapping("/{id}/kembali")
    public PeminjamanResponse kembalikan(@PathVariable Long id) {
        return service.kembalikan(id);
    }
}
