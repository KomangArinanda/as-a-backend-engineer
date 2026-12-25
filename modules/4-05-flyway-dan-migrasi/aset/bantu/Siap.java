package lab.idp.toko;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Berkas bantu: mencetak satu baris kalau aplikasi berhasil start. */
@Component
class Siap implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        System.out.println(">> aplikasi start: OK");
    }
}
