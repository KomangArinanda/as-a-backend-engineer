package lab.idp.toko;

import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Semua perintah ke database. Tiap perintah ditulis ke log sebagai baris "SQL ...". */
@Repository
class Data {
    private static final Logger log = LoggerFactory.getLogger("jejak");

    record Pesanan(long id, String pemilik, String alamat, String status) {}

    record Item(long pesananId, String nama, int qty) {}

    private static final RowMapper<Pesanan> PESANAN = (rs, n) ->
            new Pesanan(rs.getLong("id"), rs.getString("pemilik"), rs.getString("alamat"), rs.getString("status"));
    private static final RowMapper<Item> ITEM = (rs, n) ->
            new Item(rs.getLong("pesanan_id"), rs.getString("nama"), rs.getInt("qty"));

    private final JdbcTemplate jdbc;

    Data(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private <T> List<T> baca(String sql, RowMapper<T> map, Object... isi) {
        log.info("SQL {}", sql);
        return jdbc.query(sql, map, isi);
    }

    Optional<Pesanan> cari(long id) {
        return baca("SELECT * FROM pesanan WHERE id = ?", PESANAN, id).stream().findFirst();
    }

    List<Pesanan> milik(String pemilik) {
        return baca("SELECT * FROM pesanan WHERE pemilik = ? ORDER BY id", PESANAN, pemilik);
    }

    List<Item> item(long pesananId) {
        return baca("SELECT * FROM item WHERE pesanan_id = ? ORDER BY id", ITEM, pesananId);
    }

    /** Item dari banyak pesanan sekaligus. */
    List<Item> itemBanyak(List<Long> pesananId) {
        if (pesananId.isEmpty()) {
            return List.of();
        }
        String tanya = String.join(",", pesananId.stream().map(i -> "?").toList());
        return baca("SELECT * FROM item WHERE pesanan_id IN (" + tanya + ") ORDER BY id", ITEM, pesananId.toArray());
    }

    long buat(String pemilik) {
        log.info("SQL INSERT INTO pesanan");
        return jdbc.queryForObject(
                "INSERT INTO pesanan (pemilik, alamat, status) VALUES (?, 'alamat latihan', 'DITERIMA') RETURNING id",
                Long.class, pemilik);
    }

    void ubahStatus(long id, String status) {
        log.info("SQL UPDATE pesanan SET status");
        jdbc.update("UPDATE pesanan SET status = ? WHERE id = ?", status, id);
    }
}
