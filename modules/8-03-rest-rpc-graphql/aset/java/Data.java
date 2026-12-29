package lab.idp.pesanan;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Lapisan data bersama untuk REST, gRPC, dan GraphQL. Bukan target belajar.
 * Setiap query ditulis ke log dengan awalan SQL dan diberi jeda kecil untuk
 * meniru satu round trip ke database lewat jaringan.
 */
@Repository
public class Data {

    public record Pelanggan(long id, String nama, String email, String telepon, String alamat,
            String kota, String catatanInternal, String terdaftar) {}

    public record Produk(long id, String nama, long harga, String deskripsi, int stok) {}

    public record Pesanan(long id, long pelangganId, String status, long total, String dibuat,
            String alamatKirim, String catatan) {}

    public record Item(long id, long pesananId, long produkId, int qty, long harga) {}

    /** Satu baris hasil JOIN untuk layar daftar pesanan. */
    public record BarisRingkas(long pesananId, String status, long total, String namaPelanggan,
            String namaProduk, int qty) {}

    private static final Logger log = LoggerFactory.getLogger(Data.class);

    private final JdbcClient jdbc;
    private final long jedaMs;

    public Data(JdbcClient jdbc, @Value("${lab.jeda-db-ms:5}") long jedaMs) {
        this.jdbc = jdbc;
        this.jedaMs = jedaMs;
    }

    private JdbcClient.StatementSpec query(String sql, Object... params) {
        log.info("SQL {}", sql);
        try {
            Thread.sleep(jedaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return jdbc.sql(sql).params(params);
    }

    public Pelanggan pelanggan(long id) {
        return query("SELECT * FROM pelanggan WHERE id = ?", id).query(Pelanggan.class).single();
    }

    public List<Pelanggan> pelangganBanyak(Collection<Long> id) {
        return jdbcBanyak("SELECT * FROM pelanggan WHERE id IN (:id)", id).query(Pelanggan.class).list();
    }

    public Produk produk(long id) {
        return query("SELECT * FROM produk WHERE id = ?", id).query(Produk.class).single();
    }

    public List<Produk> produkBanyak(Collection<Long> id) {
        return jdbcBanyak("SELECT * FROM produk WHERE id IN (:id)", id).query(Produk.class).list();
    }

    public Pesanan pesanan(long id) {
        return query("SELECT * FROM pesanan WHERE id = ?", id).query(Pesanan.class).single();
    }

    public Optional<Pesanan> cariPesanan(long id) {
        return query("SELECT * FROM pesanan WHERE id = ?", id).query(Pesanan.class).optional();
    }

    public List<Pesanan> pesananPelanggan(long pelangganId) {
        return query("SELECT * FROM pesanan WHERE pelanggan_id = ? ORDER BY id", pelangganId)
                .query(Pesanan.class).list();
    }

    public List<Item> item(long pesananId) {
        return query("SELECT * FROM item WHERE pesanan_id = ? ORDER BY id", pesananId).query(Item.class).list();
    }

    public List<Item> itemBanyak(Collection<Long> pesananId) {
        return jdbcBanyak("SELECT * FROM item WHERE pesanan_id IN (:id) ORDER BY id", pesananId)
                .query(Item.class).list();
    }

    public List<BarisRingkas> ringkas(long pelangganId) {
        return query("""
                SELECT p.id AS pesanan_id, p.status, p.total, c.nama AS nama_pelanggan, \
                pr.nama AS nama_produk, i.qty \
                FROM pesanan p JOIN pelanggan c ON c.id = p.pelanggan_id \
                JOIN item i ON i.pesanan_id = p.id JOIN produk pr ON pr.id = i.produk_id \
                WHERE p.pelanggan_id = ? ORDER BY p.id, i.id""", pelangganId)
                .query(BarisRingkas.class).list();
    }

    private JdbcClient.StatementSpec jdbcBanyak(String sql, Collection<Long> id) {
        log.info("SQL {}", sql);
        try {
            Thread.sleep(jedaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return jdbc.sql(sql).param("id", id);
    }
}
