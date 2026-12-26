package lab.idp.checkout;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.common.utils.Utils;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PartisiController {
    private final KafkaTemplate<String, String> kafka;
    private final KunciPemilih pemilih;

    PartisiController(KafkaTemplate<String, String> kafka, KunciPemilih pemilih) {
        this.kafka = kafka;
        this.pemilih = pemilih;
    }

    /** Hitung sendiri partisi untuk sebuah key, dengan rumus yang sama dengan producer bawaan. */
    @GetMapping("/partisi")
    String partisi(@RequestParam String key, @RequestParam int n) {
        int hash = Utils.murmur2(key.getBytes(StandardCharsets.UTF_8));
        return "key=" + key + " murmur2=" + hash + " partisi=" + (Utils.toPositive(hash) % n);
    }

    /** Kirim N event buatan dan laporkan berapa record masuk tiap partisi (dari metadata broker). */
    @PostMapping("/kirim")
    String kirim(@RequestParam String topik, @RequestParam String strategi,
                 @RequestParam(defaultValue = "5000") int jumlah) {
        List<CompletableFuture<SendResult<String, String>>> hasil = new ArrayList<>();
        for (OrderCreatedEvent e : TrafikLab.buat(jumlah)) {
            hasil.add(kafka.send(topik, pemilih.kunci(e, strategi), e.toJson()));
        }
        Map<Integer, Integer> perPartisi = new TreeMap<>();
        for (var f : hasil) {
            perPartisi.merge(f.join().getRecordMetadata().partition(), 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder("topik=" + topik + " strategi=" + strategi + " terkirim=" + jumlah + "\n");
        perPartisi.forEach((p, n) -> sb.append("p").append(p).append("=").append(n).append("\n"));
        return sb.toString();
    }

    /**
     * Kirim siklus hidup tiap order, satu putaran per status, dan tunggu ack tiap putaran.
     * Jadi urutan tulis ke broker pasti CREATED, lalu PAID, lalu SHIPPED untuk tiap order.
     */
    @PostMapping("/urut")
    String urut(@RequestParam String topik, @RequestParam String strategi,
                @RequestParam(defaultValue = "1000") int order,
                @RequestParam(defaultValue = "CREATED,PAID,SHIPPED") List<String> langkah) {
        List<OrderCreatedEvent> daftar = TrafikLab.buat(order);
        for (String status : langkah) {
            List<CompletableFuture<SendResult<String, String>>> putaran = new ArrayList<>();
            for (OrderCreatedEvent e : daftar) {
                String json = "{\"orderId\":\"" + e.orderId() + "\",\"status\":\"" + status + "\"}";
                putaran.add(kafka.send(topik, pemilih.kunci(e, strategi), json));
            }
            putaran.forEach(CompletableFuture::join);
        }
        return "topik=" + topik + " strategi=" + strategi + " order=" + order + " langkah=" + langkah + "\n";
    }
}
