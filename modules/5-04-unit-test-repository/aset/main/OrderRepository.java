package lab.idp.toko;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /** Derived: status sama, urut dari yang terbaru. */
    List<Order> findByStatusOrderByCreatedAtDesc(Order.Status status);

    /** Paging. Urutan datang dari Pageable. */
    Page<Order> findByStatus(Order.Status status, Pageable pageable);

    /** Pesanan BARU yang dibuat sebelum batas, urut dari yang terlama. Dipakai scheduler kedaluwarsa. */
    @Query("select o from Order o where o.status = lab.idp.toko.Order.Status.BARU and o.createdAt < :batas order by o.createdAt asc")
    List<Order> cariBaruSebelum(@Param("batas") Instant batas);

    /** Pesanan satu pelanggan beserta itemnya, satu query. */
    @Query("select distinct o from Order o join fetch o.items where o.customer.email = :email order by o.createdAt desc")
    List<Order> cariDenganItemByEmail(@Param("email") String email);

    /** Versi SQL asli. Memakai sintaks interval khusus PostgreSQL. */
    @Query(nativeQuery = true, value = "select * from orders where status = 'BARU' and created_at < now() - interval '24 hours' order by created_at")
    List<Order> cariBaruLebihDari24JamNative();
}
