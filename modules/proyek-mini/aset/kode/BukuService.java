package lab.idp.pinjam.service;

import java.util.List;

import lab.idp.pinjam.dto.BukuRequest;
import lab.idp.pinjam.dto.BukuResponse;
import lab.idp.pinjam.entity.Buku;
import lab.idp.pinjam.repository.BukuRepository;
import lab.idp.pinjam.repository.PeminjamanRepository;
import lab.idp.pinjam.web.KonflikException;
import lab.idp.pinjam.web.TidakDitemukanException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BukuService {
    private final BukuRepository bukuRepository;
    private final PeminjamanRepository peminjamanRepository;

    public BukuService(BukuRepository bukuRepository, PeminjamanRepository peminjamanRepository) {
        this.bukuRepository = bukuRepository;
        this.peminjamanRepository = peminjamanRepository;
    }

    public List<BukuResponse> semua() {
        return bukuRepository.findAll(Sort.by("id")).stream().map(BukuResponse::dari).toList();
    }

    public BukuResponse satu(Long id) {
        return BukuResponse.dari(cari(id));
    }

    public BukuResponse buat(BukuRequest request) {
        Buku buku = new Buku();
        isi(buku, request);
        return BukuResponse.dari(bukuRepository.save(buku));
    }

    public BukuResponse ubah(Long id, BukuRequest request) {
        Buku buku = cari(id);
        isi(buku, request);
        return BukuResponse.dari(buku);
    }

    public void hapus(Long id) {
        Buku buku = cari(id);
        // TODO Tahap 3: tolak bila buku ini punya riwayat peminjaman
        bukuRepository.delete(buku);
    }

    private void isi(Buku buku, BukuRequest request) {
        buku.setJudul(request.judul());
        buku.setPenulis(request.penulis());
        buku.setStok(request.stok());
    }

    private Buku cari(Long id) {
        return bukuRepository.findById(id)
                .orElseThrow(() -> new TidakDitemukanException("Buku " + id + " tidak ditemukan"));
    }
}
