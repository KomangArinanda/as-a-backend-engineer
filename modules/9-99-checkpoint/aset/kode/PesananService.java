package lab.idp.toko;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PesananService {

    private final JdbcTemplate primary;
    private final JdbcTemplate replica;
    private final TransactionTemplate transaksi;
    private final Pembayaran pembayaran;

    public PesananService(@Qualifier("primary") JdbcTemplate primary,
                          @Qualifier("replica") JdbcTemplate replica,
                          TransactionTemplate transaksi, Pembayaran pembayaran) {
        this.primary = primary;
        this.replica = replica;
        this.transaksi = transaksi;
        this.pembayaran = pembayaran;
    }

    // Kurangi stok, tagih pembayaran, lalu catat pesanan.
    public int pesan(String pembeli, int produkId) {
        return transaksi.execute(status -> {
            primary.update("UPDATE produk SET stok = stok - 1 WHERE id = ?", produkId);
            pembayaran.tagih();
            return primary.queryForObject("""
                    INSERT INTO pesanan (pembeli, produk_id, harga)
                    SELECT ?, id, harga FROM produk WHERE id = ? RETURNING id""",
                    Integer.class, pembeli, produkId);
        });
    }

    public int stok(int produkId) {
        return primary.queryForObject("SELECT stok FROM produk WHERE id = ?", Integer.class, produkId);
    }

    public Map<String, Object> milik(String pembeli) {
        List<Integer> id = replica.queryForList(
                "SELECT id FROM pesanan WHERE pembeli = ? ORDER BY id", Integer.class, pembeli);
        return Map.of("dari", "replica", "pesanan", id);
    }

    public Map<String, Object> laporan() {
        Long total = replica.queryForObject("SELECT coalesce(sum(harga), 0) FROM pesanan", Long.class);
        return Map.of("dari", "replica", "total", total);
    }

    // Rekap harian: satu baris per tanggal.
    public String rekap(String tanggal) {
        Integer ada = primary.queryForObject(
                "SELECT count(*) FROM rekap WHERE tanggal = ?::date", Integer.class, tanggal);
        if (ada > 0) {
            return "sudah ada";
        }
        Long total = primary.queryForObject(
                "SELECT coalesce(sum(harga), 0) FROM pesanan, pg_sleep(0.5)", Long.class);
        primary.update("INSERT INTO rekap (tanggal, total) VALUES (?::date, ?)", tanggal, total);
        return "dibuat";
    }
}
