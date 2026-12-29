public class Tukar {
    public static void main(String[] args) {
        int kiri = 3;
        int kanan = 8;
        kiri = kanan;
        kanan = kiri;
        System.out.println("kiri=" + kiri + " kanan=" + kanan);
    }
}
