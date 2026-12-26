package lab.idp.notif.web;

import lab.idp.notif.notifikasi.NotifikasiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PesananController {

    private static final Logger log = LoggerFactory.getLogger(PesananController.class);
    private final NotifikasiService notifikasi;

    public PesananController(NotifikasiService notifikasi) {
        this.notifikasi = notifikasi;
    }

    @PostMapping("/pesanan")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public String buat(@RequestParam long id) {
        notifikasi.kirim(id);
        log.info("diterima id={}", id);
        return "diterima " + id;
    }

    @PostMapping("/pesanan/massal")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public String massal(@RequestParam long dari, @RequestParam long sampai) {
        notifikasi.kirimMassal(dari, sampai);
        return "diterima " + dari + "-" + sampai;
    }
}
