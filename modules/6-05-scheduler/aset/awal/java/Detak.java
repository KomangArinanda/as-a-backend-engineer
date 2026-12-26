package lab.idp.jadwal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Job kecil yang harus berdetak tiap 2 detik. Diam berarti scheduler tersumbat. */
@Component
class Detak {
    private static final Logger log = LoggerFactory.getLogger(Detak.class);

    @Scheduled(fixedRate = 2000)
    void detak() {
        log.info("detak");
    }
}
