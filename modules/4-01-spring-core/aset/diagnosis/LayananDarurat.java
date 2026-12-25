package lab.idp.notifikasi;

import org.springframework.stereotype.Service;

@Service
public class LayananDarurat {

    private final PengirimPesan pengirim;

    public LayananDarurat(PengirimPesan pengirim) {
        this.pengirim = pengirim;
    }
}
