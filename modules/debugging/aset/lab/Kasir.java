// Kasir kantin. Cara menjalankan: java Kasir   atau   java Kasir member
public class Kasir {
    static String[] data = {
        "Nasi goreng;15000;2",
        "Mie ayam;12000;1",
        "Es teh;4000; 3",
        "Kerupuk;2000;5"
    };

    public static void main(String[] args) {
        String status = "umum";
        if (args.length > 0) {
            status = args[0];
        }

        Pesanan[] daftar = bacaSemua(data);
        cetak(daftar);

        int subtotal = hitungSubtotal(daftar);
        int diskon = hitungDiskon(subtotal, status);

        System.out.println("Subtotal: " + subtotal);
        System.out.println("Diskon: " + diskon);
        System.out.println("Total bayar: " + (subtotal - diskon));
    }

    static Pesanan[] bacaSemua(String[] baris) {
        Pesanan[] hasil = new Pesanan[baris.length];
        for (int i = 0; i < baris.length; i++) {
            hasil[i] = Pesanan.dari(baris[i]);
        }
        return hasil;
    }

    static void cetak(Pesanan[] daftar) {
        for (int i = 0; i < daftar.length; i++) {
            Pesanan p = daftar[i];
            System.out.println(p.nama + " x " + p.jumlah + " = " + p.harga * p.jumlah);
        }
    }

    static int hitungSubtotal(Pesanan[] daftar) {
        int total = 0;
        for (int i = 1; i < daftar.length; i++) {
            total = total + daftar[i].harga * daftar[i].jumlah;
        }
        return total;
    }

    // Aturan: member mendapat potongan 10 persen.
    static int hitungDiskon(int subtotal, String status) {
        if (status == "member") {
            return subtotal * (10 / 100);
        }
        return 0;
    }
}
