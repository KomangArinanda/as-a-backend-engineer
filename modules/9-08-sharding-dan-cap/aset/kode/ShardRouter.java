package lab.idp.toko;

import org.springframework.stereotype.Component;

@Component
public class ShardRouter {

    // Mengembalikan nomor shard (0 sampai jumlahShard - 1) untuk sebuah kunci.
    public int shardUntuk(int kunci, int jumlahShard) {
        // ISI 1: sekarang semua data masuk ke shard 0.
        return 0;
    }
}
