package lab.idp.toko;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /** Order BARU yang dibuat sebelum batas, yang paling lama lebih dulu. */
    @Query("select o from Order o where o.createdAt < :batas order by o.createdAt")
    List<Order> cariBaruSebelum(Instant batas);
}
