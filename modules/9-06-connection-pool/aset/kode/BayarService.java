package lab.idp.kasir;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class BayarService {

    private final Gateway gateway;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaksi;

    public BayarService(Gateway gateway, JdbcTemplate jdbc, TransactionTemplate transaksi) {
        this.gateway = gateway;
        this.jdbc = jdbc;
        this.transaksi = transaksi;
    }

    public void bayar(int jumlah) {
        // Panggilan lambat dilakukan di luar transaksi: belum ada koneksi yang dipinjam.
        gateway.tagih(jumlah);
        // Transaksi hanya membungkus pekerjaan database.
        transaksi.executeWithoutResult(status ->
                jdbc.update("INSERT INTO pembayaran (jumlah) VALUES (?)", jumlah));
    }
}
