package lab.idp.toko.latihan;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "latihan", havingValue = "laporan")
class LaporanRunner implements ApplicationRunner {

    private final LaporanService laporan;

    LaporanRunner(LaporanService laporan) { this.laporan = laporan; }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println(">> " + laporan.ringkas(1L));
    }
}
