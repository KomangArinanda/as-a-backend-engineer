// Menghitung berapa kunci yang harus pindah saat shard bertambah dari 2 menjadi 3.
public class Pindah {

    public static void main(String[] args) {
        int total = 12000;

        int pindahModulo = 0;
        for (int kunci = 0; kunci < total; kunci++) {
            if (kunci % 2 != kunci % 3) {
                pindahModulo++;
            }
        }

        // 12 bucket. Peta menyatakan bucket ke-i disimpan di shard mana.
        int[] lama = {0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1};
        int[] baru = {0, 1, 0, 1, 0, 1, 0, 1, 2, 2, 2, 2};
        int pindahBucket = 0;
        for (int kunci = 0; kunci < total; kunci++) {
            if (lama[kunci % 12] != baru[kunci % 12]) {
                pindahBucket++;
            }
        }

        System.out.println("modulo : " + pindahModulo + " dari " + total + " kunci pindah");
        System.out.println("bucket : " + pindahBucket + " dari " + total + " kunci pindah");
    }
}
