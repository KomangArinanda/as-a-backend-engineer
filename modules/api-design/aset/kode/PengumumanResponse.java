package lab.idp.papan.dto;

import java.time.Instant;
import lab.idp.papan.entity.Kategori;
import lab.idp.papan.entity.Pengumuman;

public record PengumumanResponse(Long id, String judul, String isi, Kategori kategori, Instant dibuatPada) {

    public static PengumumanResponse dari(Pengumuman p) {
        return new PengumumanResponse(p.getId(), p.getJudul(), p.getIsi(), p.getKategori(), p.getDibuatPada());
    }
}
