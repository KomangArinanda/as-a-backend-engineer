// Satu baris pesanan. Format teks: nama;harga;jumlah
public class Pesanan {
    String nama;
    int harga;
    int jumlah;

    static Pesanan dari(String teks) {
        String[] bagian = teks.split(";");
        Pesanan p = new Pesanan();
        p.nama = bagian[0];
        p.harga = Integer.parseInt(bagian[1]);
        p.jumlah = Integer.parseInt(bagian[2]);
        return p;
    }
}
