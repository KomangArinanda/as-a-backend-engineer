import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Pembuat data latihan. Berkas ini tidak perlu diubah.
public class Data {
    record Produk(String kode, String nama, long harga) {}
    record Transaksi(String kodeProduk, String email, int jumlah) {}

    static List<Produk> produk(int banyak) {
        List<Produk> hasil = new ArrayList<>();
        for (int i = 0; i < banyak; i++) {
            hasil.add(new Produk("P" + i, "Produk " + i, 1000 + i % 500));
        }
        return hasil;
    }

    static List<Transaksi> transaksi(int banyak, int banyakProduk) {
        Random acak = new Random(7); // angka 7 membuat data selalu sama
        List<Transaksi> hasil = new ArrayList<>();
        for (int i = 0; i < banyak; i++) {
            hasil.add(new Transaksi("P" + acak.nextInt(banyakProduk),
                    "u" + acak.nextInt(banyak) + "@contoh.id", 1 + acak.nextInt(3)));
        }
        return hasil;
    }
}
