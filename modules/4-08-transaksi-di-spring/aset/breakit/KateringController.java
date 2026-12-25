package lab.idp.toko.web;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import lab.idp.toko.entity.Order;
import lab.idp.toko.repository.CustomerRepository;
import lab.idp.toko.repository.OrderRepository;
import lab.idp.toko.repository.StokRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Fitur baru dari rekan: pesanan katering. "Sudah @Transactional kok."
@RestController
class KateringController {

    private final KateringService service;

    KateringController(KateringService service) {
        this.service = service;
    }

    @PostMapping("/katering")
    Map<String, Long> pesan(@RequestParam int porsi) throws KuotaDapurException {
        return Map.of("orderId", service.pesan(porsi));
    }

    @ExceptionHandler(KuotaDapurException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> penuh(Exception e) {
        return Map.of("error", e.getMessage());
    }
}

class KuotaDapurException extends Exception {
    KuotaDapurException() {
        super("kuota dapur habis");
    }
}

@Service
class KateringService {

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final StokRepository stok;

    KateringService(CustomerRepository customers, OrderRepository orders, StokRepository stok) {
        this.customers = customers;
        this.orders = orders;
        this.stok = stok;
    }

    @Transactional
    public Long pesan(int porsi) throws KuotaDapurException {
        Order order = new Order("KTR-" + UUID.randomUUID().toString().substring(0, 8),
                customers.getReferenceById(1L));
        order.addItem("Nasi Goreng", porsi, new BigDecimal("28000"));
        orders.save(order);
        stok.kurangi("Nasi Goreng", porsi);
        // Dapur hanya sanggup 20 porsi per pesanan.
        if (porsi > 20) {
            throw new KuotaDapurException();
        }
        return order.getId();
    }
}
