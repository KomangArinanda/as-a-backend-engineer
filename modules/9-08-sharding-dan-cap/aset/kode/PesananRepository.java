package lab.idp.toko;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PesananRepository {

    private static final String SISIP = "insert into pesanan (pembeli_id, toko_id, total) values (?, ?, ?)";

    private final List<JdbcTemplate> shards;
    private final ShardRouter router;

    public PesananRepository(ShardConfig.Shards shards, ShardRouter router) {
        this.shards = shards.semua();
        this.router = router;
    }

    private int nomorShard(int pembeliId, int tokoId) {
        return router.shardUntuk(KunciShard.ambil(pembeliId, tokoId), shards.size());
    }

    public Map<String, Object> buat(int pembeliId, int tokoId, int total) {
        int nomor = nomorShard(pembeliId, tokoId);
        Long id = shards.get(nomor).queryForObject(SISIP + " returning id", Long.class, pembeliId, tokoId, total);
        return Map.of("id", id, "shard", nomor);
    }

    public Map<String, Object> milikPembeli(int pembeliId) {
        List<Integer> diperiksa = new ArrayList<>();
        if (KunciShard.NAMA.equals("pembeli_id")) {
            diperiksa.add(router.shardUntuk(pembeliId, shards.size()));
        } else {
            // Kunci bukan pembeli, jadi pesanannya bisa ada di shard mana saja.
            for (int i = 0; i < shards.size(); i++) {
                diperiksa.add(i);
            }
        }
        long jumlah = 0;
        for (int nomor : diperiksa) {
            jumlah += shards.get(nomor).queryForObject(
                    "select count(*) from pesanan where pembeli_id = ?", Long.class, pembeliId);
        }
        return Map.of("jumlah", jumlah, "shard_diperiksa", diperiksa);
    }

    // Total seluruh penjualan sebuah toko.
    public Map<String, Object> totalToko(int tokoId) {
        String sql = "select coalesce(sum(total), 0) from pesanan where toko_id = ?";
        // ISI 2: sekarang hanya shard 0 yang ditanya.
        long total = shards.get(0).queryForObject(sql, Long.class, tokoId);
        return Map.of("toko", tokoId, "total", total);
    }

    // Jumlah baris di tiap shard.
    public Map<String, Object> sebaran() {
        Map<String, Object> hasil = new LinkedHashMap<>();
        for (int i = 0; i < shards.size(); i++) {
            hasil.put("s" + i, shards.get(i).queryForObject("select count(*) from pesanan", Long.class));
        }
        return hasil;
    }

    // Mengosongkan data lalu membuat pesanan tiruan. Toko 1 sangat ramai: 8 dari 10 pesanan.
    public Map<String, Object> simulasi(int jumlah) {
        List<List<Object[]>> perShard = new ArrayList<>();
        for (JdbcTemplate shard : shards) {
            shard.execute("truncate pesanan");
            perShard.add(new ArrayList<>());
        }
        for (int i = 0; i < jumlah; i++) {
            int pembeli = i % 200 + 1;
            int toko = i % 10 < 8 ? 1 : 2 + i % 7;
            perShard.get(nomorShard(pembeli, toko)).add(new Object[] {pembeli, toko, 10000});
        }
        for (int i = 0; i < shards.size(); i++) {
            shards.get(i).batchUpdate(SISIP, perShard.get(i));
        }
        return sebaran();
    }
}
