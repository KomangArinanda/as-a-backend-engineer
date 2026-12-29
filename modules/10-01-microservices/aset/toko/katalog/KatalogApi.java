package lab.idp.toko.katalog;

/** Satu-satunya pintu yang boleh dipakai modul pesanan untuk berurusan dengan katalog. */
public interface KatalogApi {
    Produk produk(long id);

    void kurangiStok(long id, int jumlah);
}
