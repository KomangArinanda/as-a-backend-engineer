package lab.idp.toko;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProdukService {

    private final JdbcTemplate jdbc;

    public ProdukService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> ambil(int id) {
        // pg_sleep(0.05) meniru query yang butuh 50 milidetik di database.
        return jdbc.queryForMap(
                "SELECT id, nama, harga, deskripsi FROM produk, pg_sleep(0.05) WHERE id = ?", id);
    }
}
