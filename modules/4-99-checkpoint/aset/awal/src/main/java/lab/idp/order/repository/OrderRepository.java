package lab.idp.order.repository;

import java.util.Optional;
import lab.idp.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("select o from Order o join fetch o.customer left join fetch o.items where o.id = :id")
    Optional<Order> findDetail(Long id);
}
