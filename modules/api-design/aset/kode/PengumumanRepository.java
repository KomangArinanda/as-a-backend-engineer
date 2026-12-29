package lab.idp.papan.repository;

import java.time.Instant;
import java.util.List;
import lab.idp.papan.entity.Kategori;
import lab.idp.papan.entity.Pengumuman;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PengumumanRepository extends JpaRepository<Pengumuman, Long> {

    // Tahap 3: dipakai bila client menyaring berdasarkan kategori
    Page<Pengumuman> findByKategori(Kategori kategori, Pageable pageable);

    // Halaman pertama feed: terbaru lebih dulu, id sebagai penentu bila waktunya sama
    List<Pengumuman> findByOrderByDibuatPadaDescIdDesc(Limit limit);

    // TODO tahap 2: ganti syarat "1 = 0" agar mengambil baris SESUDAH posisi (waktu, id)
    @Query("""
            select p from Pengumuman p
            where 1 = 0
            order by p.dibuatPada desc, p.id desc
            """)
    List<Pengumuman> sesudah(@Param("waktu") Instant waktu, @Param("id") long id, Limit limit);
}
