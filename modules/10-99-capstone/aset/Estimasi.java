// Kalkulator estimasi. Ambil angkanya dari KEBUTUHAN.md, lalu ganti tiap 0 dengan hitungan.
// Jalankan: java Estimasi.java
public class Estimasi {
    public static void main(String[] args) {
        long mahasiswa = 8_000;
        double porsiAwal = 0.70;
        long jendelaDetik = 600;
        long kelasPerMahasiswa = 7;
        long getPerPost = 4;
        long faktorPuncak = 3;
        long bytePerBaris = 200;
        long semester = 8;
        long byteJawabanGet = 20_000;
        double lamaDetik = 0.05;

        // TODO Anda:
        double postRataRata = 0;    // request POST per detik, rata-rata di jendela ramai
        double puncakTotal = 0;     // request per detik (POST + GET) pada puncak
        double penyimpananMB = 0;   // baris pendaftaran semua mahasiswa selama semua semester (1 MB = 1.000.000 byte)
        double bandwidthMB = 0;     // MB per detik yang dikirim untuk GET pada puncak
        double bersamaan = 0;       // request yang sedang diproses serentak pada puncak (hukum Little)

        System.out.printf("post_rata_rata=%.1f%n", postRataRata);
        System.out.printf("puncak_total=%.0f%n", puncakTotal);
        System.out.printf("penyimpanan_mb=%.1f%n", penyimpananMB);
        System.out.printf("bandwidth_mb_per_detik=%.1f%n", bandwidthMB);
        System.out.printf("bersamaan=%.0f%n", bersamaan);
    }
}
