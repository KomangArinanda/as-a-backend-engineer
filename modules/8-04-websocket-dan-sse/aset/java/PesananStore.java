package lab.idp.toko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/** Riwayat status pesanan di memori (paling banyak 100 per pesanan). */
@Component
public class PesananStore {
    public record Kejadian(long pesanan, long id, String status) {}

    private final Map<Long, List<Kejadian>> riwayat = new HashMap<>();
    private final List<Consumer<Kejadian>> pengamat = new CopyOnWriteArrayList<>();

    public PesananStore(Penyiar penyiar) {
        penyiar.dengarkan("pesanan", this::terima);
    }

    private void terima(String pesan) {
        String[] bagian = pesan.split("\\|", 3);
        var k = new Kejadian(Long.parseLong(bagian[0]), Long.parseLong(bagian[1]), bagian[2]);
        synchronized (this) {
            var daftar = riwayat.computeIfAbsent(k.pesanan(), p -> new ArrayList<>());
            daftar.add(k);
            if (daftar.size() > 100) daftar.removeFirst();
        }
        pengamat.forEach(p -> p.accept(k));
    }

    /** Dipanggil setiap ada status baru. */
    public void amati(Consumer<Kejadian> p) {
        pengamat.add(p);
    }

    /** Status sesudah id tertentu, urut dari yang lama. */
    public synchronized List<Kejadian> sesudah(long pesanan, long id) {
        return riwayat.getOrDefault(pesanan, List.of()).stream().filter(k -> k.id() > id).toList();
    }

    public synchronized Optional<Kejadian> terakhir(long pesanan) {
        var daftar = riwayat.getOrDefault(pesanan, List.of());
        return daftar.isEmpty() ? Optional.empty() : Optional.of(daftar.getLast());
    }
}
