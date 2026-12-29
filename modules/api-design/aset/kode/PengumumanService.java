package lab.idp.papan.service;

import java.util.List;
import lab.idp.papan.dto.*;
import lab.idp.papan.entity.Pengumuman;
import lab.idp.papan.repository.PengumumanRepository;
import lab.idp.papan.web.PermintaanSalahException;
import lab.idp.papan.web.TidakDitemukanException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PengumumanService {

    static final int UKURAN_MAKSIMAL = 50;

    private final PengumumanRepository repository;

    public PengumumanService(PengumumanRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public HalamanResponse daftar(int page, int size, String kategori, String urut) {
        // TODO tahap 1 dan 3: saat ini SEMUA data dikirim sekaligus
        List<PengumumanResponse> semua = repository.findAll().stream().map(PengumumanResponse::dari).toList();
        return new HalamanResponse(semua, 0, semua.size(), semua.size(), 1);
    }

    @Transactional(readOnly = true)
    public FeedResponse feed(String cursor, int size) {
        // TODO tahap 2: ambil satu halaman sesuai cursor, lalu susun cursor berikutnya
        return new FeedResponse(List.of(), null);
    }

    @Transactional(readOnly = true)
    public PengumumanResponse satu(long id) {
        return repository.findById(id).map(PengumumanResponse::dari)
                .orElseThrow(() -> new TidakDitemukanException("Pengumuman " + id + " tidak ditemukan"));
    }

    @Transactional
    public PengumumanResponse buat(PengumumanRequest r) {
        return PengumumanResponse.dari(repository.save(new Pengumuman(r.judul(), r.isi(), r.kategori())));
    }

    @Transactional
    public void hapus(long id) {
        Pengumuman p = repository.findById(id)
                .orElseThrow(() -> new TidakDitemukanException("Pengumuman " + id + " tidak ditemukan"));
        repository.delete(p);
    }
}
