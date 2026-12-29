package lab.idp.pinjam.dto;

// TODO Tahap 4: pasang aturan validasi
public record BukuRequest(
        String judul,
        String penulis,
        Integer stok) {
}
