package lab.idp.pinjam.dto;

import java.time.OffsetDateTime;

import lab.idp.pinjam.entity.Peminjaman;

public record PeminjamanResponse(Long id, Long bukuId, String judul, String peminjam,
        OffsetDateTime dipinjamPada, OffsetDateTime dikembalikanPada) {

    public static PeminjamanResponse dari(Peminjaman p) {
        return new PeminjamanResponse(p.getId(), p.getBuku().getId(), p.getBuku().getJudul(),
                p.getPeminjam(), p.getDipinjamPada(), p.getDikembalikanPada());
    }
}
