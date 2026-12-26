package lab.idp.checkout;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Akses tabel processed_event. Tanpa @Transactional sendiri: ikut transaksi pemanggil (REQUIRED), kecuali catatTerpisah. */
@Repository
class DedupRepo {
    private final JdbcClient db;

    DedupRepo(JdbcClient db) {
        this.db = db;
    }

    /** Pola "cek dulu": SELECT. Ada celah antara cek dan catat (K4). */
    boolean sudahAda(String group, UUID eventId) {
        return db.sql("SELECT count(*) FROM processed_event WHERE consumer_group = ? AND event_id = ?")
                .param(group).param(eventId).query(Long.class).single() > 0;
    }

    /** INSERT biasa: melempar DuplicateKeyException kalau pasangan sudah ada. */
    int catat(String group, UUID eventId) {
        return db.sql("INSERT INTO processed_event (consumer_group, event_id) VALUES (?, ?)")
                .param(group).param(eventId).update();
    }

    /** Transaksi SENDIRI: commit saat method kembali, apa pun nasib transaksi pemanggil (K3). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    int catatTerpisah(String group, UUID eventId) {
        return db.sql("INSERT INTO processed_event (consumer_group, event_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .param(group).param(eventId).update();
    }

    /** Cara benar: UNIQUE yang memutuskan. Mengembalikan 1 kalau baru, 0 kalau sudah pernah (baris ditolak diam-diam). */
    int catatJikaBaru(String group, UUID eventId) {
        return db.sql("INSERT INTO processed_event (consumer_group, event_id) VALUES (?, ?) "
                        + "ON CONFLICT (consumer_group, event_id) DO NOTHING")
                .param(group).param(eventId).update();
    }
}
