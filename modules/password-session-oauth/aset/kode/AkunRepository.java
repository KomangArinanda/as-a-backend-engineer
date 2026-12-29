package lab.idp.akun.repository;

import java.util.Optional;

import lab.idp.akun.entity.Akun;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AkunRepository extends JpaRepository<Akun, Long> {
    Optional<Akun> findByEmail(String email);

    boolean existsByEmail(String email);
}
