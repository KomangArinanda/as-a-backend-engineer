import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Membandingkan 50 query dengan koneksi baru tiap kali dan dengan satu koneksi.
public class BiayaKoneksi {

    static final String PORT = System.getenv().getOrDefault("DB_PORT", "56916");
    static final String URL = "jdbc:postgresql://localhost:" + PORT + "/idplab";
    static final String SANDI = System.getenv("DB_PASSWORD");

    static Connection buka() throws SQLException {
        return DriverManager.getConnection(URL, "kasir", SANDI);
    }

    static void query(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("SELECT 1");
        }
    }

    public static void main(String[] args) throws SQLException {
        try (Connection c = buka()) {
            query(c); // pemanasan: memuat driver
        }
        long mulai = System.nanoTime();
        for (int i = 0; i < 50; i++) {
            try (Connection c = buka()) {
                query(c);
            }
        }
        System.out.printf("koneksi baru tiap query : %.1f ms per query%n", (System.nanoTime() - mulai) / 50e6);
        try (Connection c = buka()) {
            mulai = System.nanoTime();
            for (int i = 0; i < 50; i++) {
                query(c);
            }
            System.out.printf("satu koneksi dipakai ulang: %.1f ms per query%n", (System.nanoTime() - mulai) / 50e6);
        }
    }
}
