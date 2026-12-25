package lab.idp.toko.latihan;

import lab.idp.toko.Order;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Meniru GET /orders: tiap order dicetak dengan nama pelanggan dan jumlah item. */
@Component
@ConditionalOnProperty(name = "latihan", havingValue = "daftar")
class DaftarRunner implements ApplicationRunner {

    private final DaftarRepo repo;
    private final Ukur ukur;

    DaftarRunner(DaftarRepo repo, Ukur ukur) {
        this.repo = repo;
        this.ukur = ukur;
    }

    @Override
    public void run(ApplicationArguments args) {
        ukur.jalankan("GET /orders", () -> {
            var baris = repo.daftar().stream().map(this::baris).toList();
            return "baris=" + baris.size() + " terakhir=" + baris.getLast();
        });
    }

    private String baris(Order o) {
        return o.getOrderNo() + "/" + o.getCustomer().getFullName() + "/" + o.getItems().size();
    }
}
