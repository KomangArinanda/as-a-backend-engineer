package lab.idp.notifikasi;

import org.springframework.stereotype.Component;

@Component
public class LaporanKirim {

    private final RiwayatKirim riwayat;

    public LaporanKirim(RiwayatKirim riwayat) {
        this.riwayat = riwayat;
    }

    public String format(String kanal, String pesan) {
        return "[" + kanal + "] " + pesan;
    }

    public int jumlah() {
        return riwayat.semua().size();
    }
}
