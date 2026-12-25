package lab.idp.toko.latihan;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** Halaman "order dengan item termahal": halaman pertama, 10 order. */
@Component
@ConditionalOnProperty(name = "latihan", havingValue = "halaman")
class HalamanRunner implements ApplicationRunner {

    private final HalamanRepo repo;
    private final Ukur ukur;

    HalamanRunner(HalamanRepo repo, Ukur ukur) {
        this.repo = repo;
        this.ukur = ukur;
    }

    @Override
    public void run(ApplicationArguments args) {
        ukur.jalankan("halaman termahal", () -> {
            var halaman = repo.termahal(PageRequest.of(0, 10));
            var baris = halaman.map(o -> o.getId() + ":" + o.getItems().size()).getContent();
            return "total=" + halaman.getTotalElements() + " " + baris;
        });
    }
}
