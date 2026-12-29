package lab.idp.kasir;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.springframework.stereotype.Service;

@Service
public class LaporanService {

    private final DataSource dataSource;

    public LaporanService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // ISI (tugas mandiri): ada yang dipinjam tetapi tidak pernah dikembalikan.
    public long hitungPembayaran() throws SQLException {
        Connection koneksi = dataSource.getConnection();
        Statement perintah = koneksi.createStatement();
        ResultSet hasil = perintah.executeQuery("SELECT count(*) FROM pembayaran");
        hasil.next();
        return hasil.getLong(1);
    }
}
