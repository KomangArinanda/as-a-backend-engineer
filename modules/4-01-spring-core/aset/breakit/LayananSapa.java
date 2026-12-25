package lab.idp.notifikasi;

import org.springframework.stereotype.Service;

@Service
public class LayananSapa {

    private String penggunaAktif;

    public String sapa(String nama, long jedaMs) throws InterruptedException {
        this.penggunaAktif = nama;
        Thread.sleep(jedaMs);
        return "Halo, " + penggunaAktif;
    }
}
