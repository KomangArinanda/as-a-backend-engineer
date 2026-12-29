import java.util.*;

public class Ukur {
    public static void main(String[] args) {
        for (int n : new int[] {1_000, 10_000, 100_000}) {
            ukur(n);
        }
    }

    static void ukur(int n) {
        int[] angka = new int[n];
        Set<Integer> himpunan = new HashSet<>();
        for (int i = 0; i < n; i++) {
            angka[i] = i;
            himpunan.add(i);
        }

        long satuSatu = 0;
        long belahDua = 0;
        for (int k = 0; k < 1000; k++) {
            int dicari = (int) ((long) k * n / 1000);
            // cara 1: periksa dari depan
            for (int x : angka) {
                satuSatu++;
                if (x == dicari) break;
            }
            // cara 2: data urut, buang separuh tiap langkah
            int kiri = 0, kanan = n - 1;
            while (kiri <= kanan) {
                belahDua++;
                int tengah = (kiri + kanan) / 2;
                if (angka[tengah] == dicari) break;
                if (angka[tengah] < dicari) kiri = tengah + 1;
                else kanan = tengah - 1;
            }
        }

        // cara 3: HashSet
        int ketemu = 0;
        for (int k = 0; k < 1000; k++) {
            if (himpunan.contains((int) ((long) k * n / 1000))) ketemu++;
        }

        System.out.println("n=" + n
                + " satu-satu=" + satuSatu / 1000
                + " belah-dua=" + belahDua / 1000
                + " ketemu-di-set=" + ketemu);
    }
}
