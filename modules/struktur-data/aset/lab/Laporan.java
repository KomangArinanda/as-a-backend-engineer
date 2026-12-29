import java.util.ArrayList;
import java.util.List;

public class Laporan {
    public static void main(String[] args) {
        int banyak = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        List<Data.Produk> produk = Data.produk(20_000);
        List<Data.Transaksi> transaksi = Data.transaksi(banyak, produk.size());

        long mulai = System.nanoTime();
        long omzet = hitungOmzet(produk, transaksi);
        long selesaiOmzet = System.nanoTime();
        int pembeli = hitungPembeli(transaksi);
        long selesai = System.nanoTime();

        System.out.println("Transaksi     : " + banyak);
        System.out.println("Omzet         : " + omzet);
        System.out.println("Pembeli unik  : " + pembeli);
        System.out.println("Waktu omzet   : " + (selesaiOmzet - mulai) / 1_000_000 + " ms");
        System.out.println("Waktu pembeli : " + (selesai - selesaiOmzet) / 1_000_000 + " ms");
    }

    static long hitungOmzet(List<Data.Produk> produk, List<Data.Transaksi> transaksi) {
        long total = 0;
        for (Data.Transaksi t : transaksi) {
            for (Data.Produk p : produk) {
                if (p.kode().equals(t.kodeProduk())) {
                    total += p.harga() * t.jumlah();
                    break;
                }
            }
        }
        return total;
    }

    static int hitungPembeli(List<Data.Transaksi> transaksi) {
        List<String> sudah = new ArrayList<>();
        for (Data.Transaksi t : transaksi) {
            if (!sudah.contains(t.email())) {
                sudah.add(t.email());
            }
        }
        return sudah.size();
    }
}
