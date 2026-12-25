package lab.idp.toko.latihan;

import jakarta.persistence.EntityManager;
import lab.idp.toko.Customer;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@ConditionalOnProperty(name = "latihan", havingValue = "slide")
class PersistenceContextDemo implements ApplicationRunner {

    private final EntityManager em;
    private final TransactionTemplate tx;

    PersistenceContextDemo(EntityManager em, TransactionTemplate tx) {
        this.em = em;
        this.tx = tx;
    }

    @Override
    public void run(ApplicationArguments args) {
        tx.executeWithoutResult(s -> {
            Customer a = em.find(Customer.class, 1L);
            Customer b = em.find(Customer.class, 1L);
            System.out.println(">> a == b: " + (a == b));
            a.setFullName("Budi S");                        // dirty checking: UPDATE saat commit
            em.clear();                                     // semua entity menjadi detached
            Customer c = em.find(Customer.class, 1L);       // SELECT lagi
            System.out.println(">> c: " + c.getFullName());
        });
        System.out.println(">> transaksi selesai");
    }
}
