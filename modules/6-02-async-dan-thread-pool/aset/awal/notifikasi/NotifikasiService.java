package lab.idp.notif.notifikasi;

import org.springframework.stereotype.Service;

/** Keadaan awal: semuanya sinkron. Ini yang kamu ubah di tugas mandiri. */
@Service
public class NotifikasiService {

    private final PengirimEmail pengirim;

    public NotifikasiService(PengirimEmail pengirim) {
        this.pengirim = pengirim;
    }

    public void kirim(long id) {
        pengirim.kirim(id);
    }

    public void kirimMassal(long dari, long sampai) {
        for (long id = dari; id <= sampai; id++) {
            this.kirim(id);
        }
    }
}
