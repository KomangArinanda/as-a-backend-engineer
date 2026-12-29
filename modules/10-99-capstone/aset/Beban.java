import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Semaphore;

// Generator beban kecil, hanya ke 127.0.0.1.
// Pakai: java -Xmx128m Beban.java <jumlah> <paralel> <kelas-pertama> <banyak-kelas> [kembar]
// Tiap request memakai mahasiswa berbeda. Dengan "kembar", semua memakai mahasiswa yang sama.
public class Beban {

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.out.println("pakai: java -Xmx128m Beban.java <jumlah> <paralel> <kelas-pertama> <banyak-kelas> [kembar]");
            return;
        }
        int jumlah = Integer.parseInt(args[0]);
        int paralel = Integer.parseInt(args[1]);
        int pertama = Integer.parseInt(args[2]);
        int banyak = Integer.parseInt(args[3]);
        boolean kembar = args.length > 4 && args[4].equals("kembar");
        if (jumlah < 1 || jumlah > 1000 || paralel < 1 || paralel > 50 || banyak < 1) {
            System.out.println("batas lab: jumlah 1-1000, paralel 1-50");
            return;
        }
        String awalan = "m" + System.currentTimeMillis();
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5)).build();
        var izin = new Semaphore(paralel);
        List<Long> lama = Collections.synchronizedList(new ArrayList<>());
        List<Integer> kode = Collections.synchronizedList(new ArrayList<>());
        List<Thread> pekerja = new ArrayList<>();
        long awal = System.nanoTime();
        for (int i = 0; i < jumlah; i++) {
            izin.acquire();
            String siapa = kembar ? awalan : awalan + "-" + i;
            URI alamat = URI.create("http://127.0.0.1:"
                    + System.getenv().getOrDefault("APP_PORT", "59090")
                    + "/api/krs?kelas=" + (pertama + i % banyak));
            pekerja.add(Thread.ofVirtual().start(() -> {
                long mulai = System.nanoTime();
                int status = -1;
                try {
                    var req = HttpRequest.newBuilder(alamat).timeout(Duration.ofSeconds(30))
                            .header("X-Mahasiswa", siapa)
                            .POST(HttpRequest.BodyPublishers.noBody()).build();
                    status = http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
                } catch (Exception e) {
                    status = -1;
                } finally {
                    lama.add(System.nanoTime() - mulai);
                    kode.add(status);
                    izin.release();
                }
            }));
        }
        for (Thread t : pekerja) {
            t.join();
        }
        double total = (System.nanoTime() - awal) / 1e9;
        List<Long> urut = new ArrayList<>(lama);
        Collections.sort(urut);
        long ok = kode.stream().filter(k -> k == 200).count();
        long penuh = kode.stream().filter(k -> k == 409).count();
        System.out.printf("request=%d kode200=%d kode409=%d lain=%d%n",
                jumlah, ok, penuh, jumlah - ok - penuh);
        System.out.printf("throughput=%.0f p50=%.0f p95=%.0f p99=%.0f%n",
                jumlah / total, persentil(urut, 50), persentil(urut, 95), persentil(urut, 99));
    }

    // Lama dalam milidetik pada persentil p.
    static double persentil(List<Long> urut, int p) {
        int posisi = (int) Math.ceil(p / 100.0 * urut.size());
        return urut.get(Math.max(posisi, 1) - 1) / 1e6;
    }
}
