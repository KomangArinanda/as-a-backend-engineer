package lab.idp.toko.latihan;

import java.util.List;
import lab.idp.toko.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface DaftarRepo extends JpaRepository<Order, Long> {

    @Query("select o from Order o order by o.id")
    List<Order> daftar();
}
