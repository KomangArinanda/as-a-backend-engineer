package lab.idp.checkout;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Akses tabel processed_event (7-05). Tanpa @Transactional sendiri: ikut transaksi pemanggil. */
@Repository
class DedupRepo {
    private final JdbcClient db;

    DedupRepo(JdbcClient db) {
        this.db = db;
    }

    /** UNIQUE yang memutuskan. Mengembalikan 1 kalau baru, 0 kalau pasangan (group, eventId) sudah pernah ada. */
    int catatJikaBaru(String group, UUID eventId) {
        return db.sql("INSERT INTO processed_event (consumer_group, event_id) VALUES (?, ?) "
                        + "ON CONFLICT (consumer_group, event_id) DO NOTHING")
                .param(group).param(eventId).update();
    }
}
