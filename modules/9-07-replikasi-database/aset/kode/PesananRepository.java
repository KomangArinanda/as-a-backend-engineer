package lab.idp.toko;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PesananRepository {

    private final JdbcTemplate primary;
    private final JdbcTemplate replica;

    public PesananRepository(@Qualifier("primary") JdbcTemplate primary,
                             @Qualifier("replica") JdbcTemplate replica) {
        this.primary = primary;
        this.replica = replica;
    }

    // Tulis: selalu ke primary.
    public int buat(String pemesan, int menuId) {
        return primary.queryForObject(
                "INSERT INTO pesanan (pemesan, menu_id) VALUES (?, ?) RETURNING id",
                Integer.class, pemesan, menuId);
    }

    // ISI 1 (tugas mandiri): daftar menu hanya dibaca.
    public Map<String, Object> menu() {
        JdbcTemplate jdbc = primary;
        return Map.of("dari", asal(jdbc),
                "menu", jdbc.queryForList("SELECT id, nama, harga FROM menu ORDER BY id"));
    }

    // ISI 2 (tugas mandiri): satu pesanan dibaca berdasarkan id.
    public Map<String, Object> satu(int id) {
        JdbcTemplate jdbc = primary;
        List<Map<String, Object>> baris =
                jdbc.queryForList("SELECT id, pemesan, menu_id FROM pesanan WHERE id = ?", id);
        return Map.of("dari", asal(jdbc), "pesanan", baris);
    }

    // Bertanya kepada server: apakah Anda replica?
    private String asal(JdbcTemplate jdbc) {
        return jdbc.queryForObject(
                "SELECT CASE WHEN pg_is_in_recovery() THEN 'replica' ELSE 'primary' END", String.class);
    }
}
