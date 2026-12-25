package lab.idp.toko.latihan;

import lab.idp.toko.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface HalamanRepo extends JpaRepository<Order, Long> {

    @Query(value = "select o from Order o join fetch o.customer join fetch o.items i order by i.unitPrice desc, o.id",
            countQuery = "select count(o) from Order o")
    Page<Order> termahal(Pageable halaman);
}
