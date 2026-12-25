package lab.idp.toko.repository;

import java.util.Optional;
import lab.idp.toko.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // Halaman order beserta pelanggannya, tanpa N+1.
    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Order> findAll(Pageable pageable);

    // Satu order lengkap dalam satu query.
    @Query("select o from Order o join fetch o.customer left join fetch o.items where o.id = :id")
    Optional<Order> findDetail(Long id);

    @Query("select o from Order o join fetch o.customer left join fetch o.items where o.orderNo = :orderNo")
    Optional<Order> findDetailByOrderNo(String orderNo);
}
