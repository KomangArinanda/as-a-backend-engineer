import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

// Generator beban. Pakai: java -Xmx128m Beban.java serentak=N detik=N
public class Beban {

    static final String DASAR = "http://127.0.0.1:" + System.getenv().getOrDefault("APP_PORT", "59040");
    static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build();
    static volatile boolean selesai;
    static int puncakAktif;
    static int puncakAntre;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("pakai: java -Xmx128m Beban.java serentak=N detik=N");
            return;
        }
        int serentak = Integer.parseInt(args[0].replace("serentak=", ""));
        int detik = Integer.parseInt(args[1].replace("detik=", ""));
        if (serentak < 1 || serentak > 60 || detik < 1 || detik > 20) {
            System.out.println("batas lab: serentak 1-60, detik 1-20");
            return;
        }
        List<Long> lama = Collections.synchronizedList(new ArrayList<>());
        List<Integer> gagal = Collections.synchronizedList(new ArrayList<>());
        Thread pantau = Thread.ofVirtual().start(Beban::pantau);
        var cpu = (com.sun.management.OperatingSystemMXBean)
                java.lang.management.ManagementFactory.getOperatingSystemMXBean();
        long cpuAwal = cpu.getProcessCpuTime();
        long awal = System.nanoTime();
        long akhir = awal + detik * 1_000_000_000L;
        List<Thread> pekerja = new ArrayList<>();
        for (int i = 0; i < serentak; i++) {
            Random acak = new Random(i);
            // Tiap pekerja: kirim, tunggu jawaban, catat lamanya, ulangi.
            pekerja.add(Thread.ofVirtual().start(() -> {
                while (System.nanoTime() < akhir) {
                    long mulai = System.nanoTime();
                    int status = kirim("/api/produk/" + (1 + acak.nextInt(1000)));
                    lama.add(System.nanoTime() - mulai);
                    if (status != 200) {
                        gagal.add(status);
                    }
                }
            }));
        }
        for (Thread t : pekerja) {
            t.join();
        }
        double total = (System.nanoTime() - awal) / 1e9;
        double cpuPersen = (cpu.getProcessCpuTime() - cpuAwal) / 1e9 / total * 100;
        selesai = true;
        pantau.join();
        List<Long> urut = new ArrayList<>(lama);
        Collections.sort(urut);
        double rata = urut.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
        System.out.printf("request=%d gagal=%d%n", urut.size(), gagal.size());
        System.out.printf("throughput=%.0f request/detik%n", urut.size() / total);
        System.out.printf("rata_rata=%.0fms p50=%.0fms p95=%.0fms p99=%.0fms maks=%.0fms%n",
                rata, persentil(urut, 50), persentil(urut, 95), persentil(urut, 99), persentil(urut, 100));
        System.out.printf("koneksi_aktif_puncak=%d antrean_puncak=%d%n", puncakAktif, puncakAntre);
        System.out.printf("cpu_generator=%.0f%% (100%% = satu CPU penuh)%n", cpuPersen);
    }

    // Nilai pada urutan ke-(p% x jumlah, dibulatkan ke atas) dari daftar terurut.
    static double persentil(List<Long> urut, int p) {
        if (urut.isEmpty()) {
            return 0;
        }
        int posisi = (int) Math.ceil(p / 100.0 * urut.size());
        return urut.get(Math.max(posisi, 1) - 1) / 1e6;
    }

    static int kirim(String path) {
        try {
            var req = HttpRequest.newBuilder(URI.create(DASAR + path)).timeout(Duration.ofSeconds(10)).build();
            return HTTP.send(req, HttpResponse.BodyHandlers.ofString()).statusCode();
        } catch (Exception e) {
            return -1;
        }
    }

    // Membaca angka pool dari aplikasi tiap 0,2 detik dan menyimpan yang tertinggi.
    static void pantau() {
        while (!selesai) {
            puncakAktif = Math.max(puncakAktif, metrik("active"));
            puncakAntre = Math.max(puncakAntre, metrik("pending"));
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    static int metrik(String nama) {
        try {
            var req = HttpRequest.newBuilder(URI.create(DASAR + "/actuator/metrics/hikaricp.connections." + nama))
                    .timeout(Duration.ofSeconds(2)).build();
            var m = Pattern.compile("\"value\":([0-9.]+)")
                    .matcher(HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body());
            return m.find() ? (int) Double.parseDouble(m.group(1)) : 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
