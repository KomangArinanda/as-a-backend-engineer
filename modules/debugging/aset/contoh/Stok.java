public class Stok {
    public static void main(String[] args) {
        int stok = 20;
        jual(stok, 5);
        stok = tambah(stok, 10);
        System.out.println("Sisa stok: " + stok);
    }

    static int jual(int stok, int banyak) {
        return stok - banyak;
    }

    static int tambah(int stok, int banyak) {
        return stok + banyak;
    }
}
