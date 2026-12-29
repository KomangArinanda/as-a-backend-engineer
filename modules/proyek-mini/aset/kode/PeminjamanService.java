package lab.idp.pinjam.service;

import java.util.List;

import lab.idp.pinjam.dto.PeminjamanResponse;
import lab.idp.pinjam.dto.PinjamRequest;
import lab.idp.pinjam.entity.Buku;
import lab.idp.pinjam.entity.Peminjaman;
import lab.idp.pinjam.repository.BukuRepository;
import lab.idp.pinjam.repository.PeminjamanRepository;
import lab.idp.pinjam.web.KonflikException;
import lab.idp.pinjam.web.TidakDitemukanException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PeminjamanService {
    private final BukuRepository bukuRepository;
    private final PeminjamanRepository peminjamanRepository;

    public PeminjamanService(BukuRepository bukuRepository, PeminjamanRepository peminjamanRepository) {
        this.bukuRepository = bukuRepository;
        this.peminjamanRepository = peminjamanRepository;
    }

    public List<PeminjamanResponse> semua() {
        return peminjamanRepository.findAllByOrderById().stream().map(PeminjamanResponse::dari).toList();
    }

    public PeminjamanResponse pinjam(PinjamRequest request) {
        // TODO Tahap 3 (lihat lab.md)
        throw new UnsupportedOperationException("pinjam belum dibuat");
    }

    public PeminjamanResponse kembalikan(Long id) {
        // TODO Tahap 3 (lihat lab.md)
        throw new UnsupportedOperationException("kembalikan belum dibuat");
    }
}
