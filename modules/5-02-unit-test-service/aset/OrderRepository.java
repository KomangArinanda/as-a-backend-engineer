package lab.idp.toko;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Batas ke penyimpanan. Di Track 5 level ini selalu di-mock. */
public interface OrderRepository {

    Pesanan simpan(Pesanan pesanan);

    Optional<Pesanan> cariById(long id);

    int stok(String kode);

    void ubahStok(String kode, int selisih);

    /** Pesanan berstatus BARU yang dibuat sebelum {@code batas}. */
    List<Pesanan> cariBaruSebelum(Instant batas);
}
