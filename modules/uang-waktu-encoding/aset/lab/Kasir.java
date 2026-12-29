import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Kasir {
    record Barang(String nama, BigDecimal jumlah, BigDecimal harga) {}

    static final BigDecimal TARIF_PAJAK = new BigDecimal("0.11");

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        List<Barang> daftar = baca(Path.of("belanja.csv"));
        BigDecimal subtotal = subtotal(daftar);
        BigDecimal pajak = pajak(subtotal);
        for (Barang b : daftar) {
            out.println(b.nama() + " | huruf=" + jumlahHuruf(b.nama())
                    + " | byte=" + b.nama().getBytes(StandardCharsets.UTF_8).length);
        }
        out.println("Subtotal : " + subtotal.toPlainString());
        out.println("Pajak    : " + pajak.toPlainString());
        out.println("Total    : " + subtotal.add(pajak).toPlainString());
    }

    static List<Barang> baca(Path berkas) throws IOException {
        List<Barang> hasil = new ArrayList<>();
        for (String baris : Files.readAllLines(berkas, StandardCharsets.UTF_8)) {
            String[] k = baris.split(";");
            hasil.add(new Barang(k[0], new BigDecimal(k[1]), new BigDecimal(k[2])));
        }
        return hasil;
    }

    // TODO 1: jumlahkan (jumlah x harga) semua barang, lalu jadikan 2 angka di belakang koma, HALF_UP.
    static BigDecimal subtotal(List<Barang> daftar) {
        return BigDecimal.ZERO;
    }

    // TODO 2: pajak = subtotal x TARIF_PAJAK, dibulatkan ke rupiah utuh (0 angka di belakang koma), HALF_UP.
    static BigDecimal pajak(BigDecimal subtotal) {
        return BigDecimal.ZERO;
    }

    // TODO 3: banyaknya karakter Unicode (code point) pada nama, bukan banyaknya byte.
    static int jumlahHuruf(String nama) {
        return 0;
    }
}
