package lab.idp.toko;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Implementasi produksi OrderRepository. Di modul 5-02 kelas ini TIDAK dijalankan
 * (tidak ada DataSource): tes service memakai mock. SQL-nya baru diuji di 5-04.
 */
public class JdbcOrderRepository implements OrderRepository {

    static final String SQL_BARU_SEBELUM =
            "SELECT id, pelanggan, status, total_amount, created_at FROM orders "
            + "WHERE status = 'BARU' AND created_at < ?";

    private final DataSource dataSource;

    public JdbcOrderRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Pesanan> cariBaruSebelum(Instant batas) {
        var hasil = new ArrayList<Pesanan>();
        try (var koneksi = dataSource.getConnection();
             var stmt = koneksi.prepareStatement(SQL_BARU_SEBELUM)) {
            stmt.setTimestamp(1, Timestamp.from(batas));
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    var p = new Pesanan(rs.getString("pelanggan"), List.of(), rs.getBigDecimal("total_amount"),
                            rs.getTimestamp("created_at").toInstant());
                    p.setId(rs.getLong("id"));
                    hasil.add(p);
                }
            }
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
        return hasil;
    }

    // Sisa method sengaja belum ada: modul 5-04 melengkapinya bersama tesnya.
    @Override public Pesanan simpan(Pesanan pesanan) { throw new UnsupportedOperationException(); }
    @Override public Optional<Pesanan> cariById(long id) { throw new UnsupportedOperationException(); }
    @Override public int stok(String kode) { throw new UnsupportedOperationException(); }
    @Override public void ubahStok(String kode, int selisih) { throw new UnsupportedOperationException(); }
}
