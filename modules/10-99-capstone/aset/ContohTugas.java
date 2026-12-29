// Contoh estimasi untuk layanan pengumpulan tugas. Jalankan: java ContohTugas.java
public class ContohTugas {
    public static void main(String[] args) {
        long mahasiswa = 1_200;
        double mbPerBerkas = 5;
        double detikPerUnggah = 8;

        // Dugaan pertama: unggahan tersebar rata sepanjang hari.
        cetak("rata-rata sehari", mahasiswa / 86_400.0, mbPerBerkas, detikPerUnggah);

        // Data semester lalu: 60% mengumpulkan dalam 10 menit terakhir, puncaknya 3 kali rata-rata.
        double jendela = mahasiswa * 0.60 / 600;
        cetak("10 menit terakhir", jendela, mbPerBerkas, detikPerUnggah);
        cetak("puncak", jendela * 3, mbPerBerkas, detikPerUnggah);
    }

    static void cetak(String nama, double perDetik, double mb, double detik) {
        System.out.printf("%-18s unggah_per_detik=%.3f masuk_mb_per_detik=%.2f bersamaan=%.2f%n",
                nama, perDetik, perDetik * mb, perDetik * detik);
    }
}
