package lab.idp.order.service;

import java.math.BigDecimal;
import lab.idp.order.entity.Customer;
import lab.idp.order.repository.CustomerRepository;
import lab.idp.order.repository.RingkasanRepository;
import org.springframework.stereotype.Service;

@Service
public class RingkasanService {

    public record Ringkasan(Long pelangganId, String nama, long jumlahOrder, BigDecimal totalBelanja) {}

    private final CustomerRepository customers;
    private final RingkasanRepository angkaRepo;

    private Customer pelanggan;

    RingkasanService(CustomerRepository customers, RingkasanRepository angkaRepo) {
        this.customers = customers;
        this.angkaRepo = angkaRepo;
    }

    public Ringkasan ringkas(Long id) {
        pelanggan = customers.findById(id).orElseThrow();
        var angka = angkaRepo.angka(id);
        return new Ringkasan(pelanggan.getId(), pelanggan.getFullName(),
                angka.jumlahOrder(), angka.totalBelanja());
    }
}
