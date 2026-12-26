package lab.idp.checkout;

import java.util.ArrayList;
import java.util.List;

/** Trafik buatan yang selalu sama: order o-00001 dan seterusnya, 200 pelanggan. */
final class TrafikLab {
    private TrafikLab() {}

    static List<OrderCreatedEvent> buat(int jumlah) {
        List<OrderCreatedEvent> daftar = new ArrayList<>(jumlah);
        for (int i = 1; i <= jumlah; i++) {
            daftar.add(new OrderCreatedEvent(String.format("o-%05d", i), String.format("c-%03d", 1 + (i % 200)),
                    10_000L + (i % 50) * 1_000L));
        }
        return daftar;
    }
}
