import java.util.*;

public class Pasangan {
    public static void main(String[] args) {
        for (int n : new int[] {1_000, 10_000, 20_000}) {
            List<Integer> nomor = new ArrayList<>();
            for (int i = 0; i < n; i++) nomor.add(i);

            long mulai = System.nanoTime();
            long banding = 0;
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    banding++;
                    if (nomor.get(i).equals(nomor.get(j))) System.out.println("dobel");
                }
            }
            long tengah = System.nanoTime();

            Set<Integer> terlihat = new HashSet<>();
            long cek = 0;
            for (Integer x : nomor) {
                cek++;
                if (!terlihat.add(x)) System.out.println("dobel");
            }
            long akhir = System.nanoTime();

            System.out.println("n=" + n + " loop-bersarang=" + banding + " ("
                    + (tengah - mulai) / 1_000_000 + " ms) set=" + cek + " ("
                    + (akhir - tengah) / 1_000_000 + " ms)");
        }
    }
}
