package lab.idp.jadwal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Mengirim laporan ke mitra. Mitranya sedang lambat. */
@Component
class LaporanJob {
    private static final Logger log = LoggerFactory.getLogger(LaporanJob.class);

    @Scheduled(initialDelay = 5000, fixedDelay = 1000)
    void kirimLaporan() throws InterruptedException {
        log.info("laporan mulai");
        Thread.sleep(60_000);
        log.info("laporan selesai");
    }
}
