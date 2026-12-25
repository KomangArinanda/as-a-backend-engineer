package lab.idp.toko.latihan;

import lab.idp.toko.Order;
import lab.idp.toko.OrderRepository;
import org.springframework.stereotype.Service;

@Service
class LaporanService {

    private final OrderRepository orders;

    LaporanService(OrderRepository orders) { this.orders = orders; }

    String ringkas(long id) {
        Order o = orders.findById(id).orElseThrow();
        return o.getOrderNo() + ": " + o.getItems().size() + " item";
    }
}
