public class Belanja {
    public static void main(String[] args) {
        int[] harga = {12000, 8000, 15000, 7000, 9000, 110000, 6000, 13000};
        int total = 0;
        for (int i = 0; i < harga.length; i++) {
            total = total + harga[i];
        }
        System.out.println("Total: " + total);
    }
}
