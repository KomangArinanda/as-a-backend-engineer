package lab.idp.toko;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.penyiar", havingValue = "lokal", matchIfMissing = true)
public class PenyiarLokal implements Penyiar {
    private final Map<String, List<Consumer<String>>> penerima = new ConcurrentHashMap<>();

    @Override
    public void siarkan(String saluran, String pesan) {
        penerima.getOrDefault(saluran, List.of()).forEach(p -> p.accept(pesan));
    }

    @Override
    public void dengarkan(String saluran, Consumer<String> p) {
        penerima.computeIfAbsent(saluran, s -> new CopyOnWriteArrayList<>()).add(p);
    }
}
