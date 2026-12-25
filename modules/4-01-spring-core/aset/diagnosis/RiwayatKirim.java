package lab.idp.notifikasi;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RiwayatKirim {

    private final LaporanKirim laporan;
    private final List<String> catatan = new ArrayList<>();

    public RiwayatKirim(LaporanKirim laporan) {
        this.laporan = laporan;
    }

    public void catat(String kanal, String pesan) {
        catatan.add(laporan.format(kanal, pesan));
    }

    public List<String> semua() {
        return catatan;
    }
}
