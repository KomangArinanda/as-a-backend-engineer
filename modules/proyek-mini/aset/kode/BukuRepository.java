package lab.idp.pinjam.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import lab.idp.pinjam.entity.Buku;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BukuRepository extends JpaRepository<Buku, Long> {

    // Sama seperti findById, tetapi baris buku dikunci sampai transaksi selesai,
    // sehingga dua permintaan bersamaan atas buku yang sama antre (lihat K3).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Buku b where b.id = :id")
    Optional<Buku> kunciById(@Param("id") Long id);
}
