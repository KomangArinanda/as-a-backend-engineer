package lab.idp.checkout;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Alat triage lab 7-06: membaca satu topik DLQ dari awal (tanpa group, tanpa commit) dan mencetak tiap record dengan header
 * kafka_dlt-* (atau kafka_*) yang sudah didekode (partisi dan offset asal adalah int dan long biner, tidak terbaca di console consumer),
 * lalu menghitung jumlah per kelas exception. Bukan kode produksi.
 */
@RestController
class DlqController {
    private final KafkaProperties props;

    DlqController(KafkaProperties props) {
        this.props = props;
    }

    @GetMapping("/dlq")
    String dlq(@RequestParam String topik) {
        Properties p = new Properties();
        p.putAll(props.buildConsumerProperties());
        p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        p.remove(ConsumerConfig.GROUP_ID_CONFIG);
        p.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        StringBuilder out = new StringBuilder();
        Map<String, Integer> perKelas = new LinkedHashMap<>();
        try (KafkaConsumer<byte[], byte[]> c = new KafkaConsumer<>(p)) {
            List<TopicPartition> tp = c.partitionsFor(topik).stream().map(i -> new TopicPartition(topik, i.partition())).toList();
            c.assign(tp);
            c.seekToBeginning(tp);
            Map<TopicPartition, Long> akhir = c.endOffsets(tp);
            while (tp.stream().anyMatch(t -> c.position(t) < akhir.get(t))) {
                for (ConsumerRecord<byte[], byte[]> r : c.poll(Duration.ofSeconds(1))) {
                    String kelas = teks(r, "exception-cause-fqcn");
                    if (kelas.isEmpty()) kelas = teks(r, "exception-fqcn");
                    perKelas.merge(kelas, 1, Integer::sum);
                    out.append("dlq=").append(r.partition()).append("@").append(r.offset())
                            .append(" key=").append(teks(r.key()))
                            .append(" asal=").append(teks(r, "original-topic")).append("-")
                            .append(angka(r, "original-partition")).append("@").append(angka(r, "original-offset"))
                            .append(" exception=").append(kelas)
                            .append(" pesan=").append(teks(r, "exception-message").lines().findFirst().orElse(""))
                            .append(" nilai=").append(teks(r.value())).append("\n");
                }
            }
        }
        return out + "ringkasan=" + perKelas + "\n";
    }

    private static String teks(byte[] b) {
        return b == null ? "null" : new String(b, StandardCharsets.UTF_8).replace("\n", " ");
    }

    /** DefaultErrorHandler memakai awalan kafka_dlt-, retry topic memakai awalan kafka_ (K3 dan K4). */
    private static Header cari(ConsumerRecord<?, ?> r, String nama) {
        Header h = r.headers().lastHeader("kafka_dlt-" + nama);
        return h != null ? h : r.headers().lastHeader("kafka_" + nama);
    }

    private static String teks(ConsumerRecord<?, ?> r, String header) {
        Header h = cari(r, header);
        return h == null ? "" : new String(h.value(), StandardCharsets.UTF_8);
    }

    /** partisi asal 4 byte (int), offset asal 8 byte (long). */
    private static long angka(ConsumerRecord<?, ?> r, String header) {
        Header h = cari(r, header);
        if (h == null) return -1;
        ByteBuffer b = ByteBuffer.wrap(h.value());
        return h.value().length == 4 ? b.getInt() : b.getLong();
    }
}
