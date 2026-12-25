package lab.idp.toko.latihan;

import java.math.BigDecimal;
import java.util.List;
import lab.idp.toko.OrderService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Pemeriksa lab. Jangan diubah. --hanya=S3 menjalankan satu skenario saja. */
@Component
@ConditionalOnProperty(name = "latihan", havingValue = "lab")
class LabRunner implements ApplicationRunner {

    private final OrderService service;
    private final Ukur ukur;

    LabRunner(OrderService service, Ukur ukur) {
        this.service = service;
        this.ukur = ukur;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> hanya = args.getOptionValues("hanya");
        if (hanya == null || hanya.contains("S1")) {
            ukur.jalankan("S1 daftar", () -> cek(service.daftar()));
        }
        if (hanya == null || hanya.contains("S2")) {
            ukur.jalankan("S2 berstatus PAID", () -> cek(service.berstatus("PAID")));
        }
        if (hanya == null || hanya.contains("S3")) {
            ukur.jalankan("S3 halaman kedua", () -> cek(service.halaman(1, 10)));
        }
        if (hanya == null || hanya.contains("S4")) {
            ukur.jalankan("S4 ringkasan", () -> {
                var r = service.ringkasan();
                BigDecimal total = r.stream().map(OrderService.Ringkas::total)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                return "baris=" + r.size() + " total=" + total.toBigInteger()
                        + " pertama=" + r.getFirst().orderNo() + "/" + r.getFirst().pelanggan();
            });
        }
    }

    private String cek(List<OrderService.Baris> b) {
        return "baris=" + b.size()
                + " item=" + b.stream().mapToInt(OrderService.Baris::jumlahItem).sum()
                + " pertama=" + b.getFirst().orderNo() + "/" + b.getFirst().pelanggan();
    }
}
