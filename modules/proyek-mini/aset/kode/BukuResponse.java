package lab.idp.pinjam.dto;

import lab.idp.pinjam.entity.Buku;

public record BukuResponse(Long id, String judul, String penulis, Integer stok) {

    public static BukuResponse dari(Buku b) {
        return new BukuResponse(b.getId(), b.getJudul(), b.getPenulis(), b.getStok());
    }
}
