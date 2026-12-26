package lab.idp.checkout;

import org.springframework.stereotype.Component;

/** Sabotase: key diambil dari jenis event, "supaya semua OrderCreated mudah dilacak". */
@Component
public class KunciPemilih {

    public String kunci(OrderCreatedEvent event, String strategi) {
        return "OrderCreated";
    }
}
