package lab.idp.pinjam.repository;

import java.util.List;

import lab.idp.pinjam.entity.Peminjaman;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PeminjamanRepository extends JpaRepository<Peminjaman, Long> {

    boolean existsByBukuId(Long bukuId);

    @EntityGraph(attributePaths = "buku")
    List<Peminjaman> findAllByOrderById();
}
