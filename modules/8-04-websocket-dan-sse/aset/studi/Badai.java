import java.util.*;

/** Studi kasus K4: kapan 1000 klien mencoba menyambung lagi selama server mati. */
public class Badai {
    public static void main(String[] args) {
        System.out.println("tanpa jitter : puncak " + puncak(false) + " percobaan per 100 ms");
        System.out.println("dengan jitter: puncak " + puncak(true) + " percobaan per 100 ms");
    }

    static int puncak(boolean jitter) {
        var acak = new Random(42);
        var ember = new HashMap<Long, Integer>();
        for (int klien = 0; klien < 1000; klien++) {
            long t = 0;
            for (int ke = 0; ke < 6; ke++) {
                long batas = Math.min(30_000, 1000L << ke); // 1, 2, 4, 8, 16, 30 detik
                t += jitter ? acak.nextLong(batas) : batas;
                ember.merge(t / 100, 1, Integer::sum);
            }
        }
        return Collections.max(ember.values());
    }
}
