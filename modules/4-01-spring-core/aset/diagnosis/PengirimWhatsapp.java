package lab.idp.notifikasi;

import org.springframework.stereotype.Component;

@Component("whatsapp")
public class PengirimWhatsapp implements PengirimPesan {
    @Override
    public String kirim(String pesan) {
        return "WHATSAPP terkirim: " + pesan;
    }
}
