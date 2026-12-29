// Kalkulator estimasi. Isi empat baris bertanda ISI, lalu: java Estimasi.java
public class Estimasi {
    public static void main(String[] args) {
        // Asumsi (angka dugaan yang boleh diganti)
        long penggunaHarian = 200_000;
        long requestPerPengguna = 30;
        double faktorPuncak = 3;
        double batasPemakaian = 0.7;          // pakai paling banyak 70% kapasitas
        long pesananPerHari = 20_000;
        double bytePerPesanan = 100;          // ganti dengan hasil ukur Anda
        double byteBadanJawaban = 500;        // ganti dengan hasil ukur Anda

        double requestPerHari = penggunaHarian * (double) requestPerPengguna;
        double detikSehari = 24 * 60 * 60;

        // ISI 1: rata-rata request per detik
        double qpsRata = 0;
        // ISI 2: request per detik pada jam puncak
        double qpsPuncak = 0;
        // ISI 3: kapasitas yang harus sanggup dilayani (ingat batasPemakaian)
        double kapasitas = 0;
        // ISI 4: byte badan jawaban yang dikirim per detik pada jam puncak
        double bytePerDetik = 0;

        double gbPerTahun = pesananPerHari * 365.0 * bytePerPesanan / 1e9;
        System.out.printf("qps_rata=%.0f qps_puncak=%.0f kapasitas_dibutuhkan=%.0f%n",
                qpsRata, qpsPuncak, kapasitas);
        System.out.printf("bandwidth_puncak=%.0f KB/detik%n", bytePerDetik / 1000);
        System.out.printf("penyimpanan_pesanan=%.2f GB/tahun%n", gbPerTahun);
    }
}
