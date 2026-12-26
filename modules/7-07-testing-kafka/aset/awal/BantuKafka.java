package lab.idp.checkout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.ListOffsetsResult;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.AcknowledgingMessageListener;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.test.utils.KafkaTestUtils;

/** Alat bantu tes Kafka. Tidak peduli broker mana yang dipakai: itu urusan kelas dasar (DasarTes atau DasarEmbedded). */
abstract class BantuKafka {

    @Autowired JdbcTemplate jdbc;
    @Autowired KafkaAdmin admin;
    @Autowired KafkaProperties props;
    @Autowired KafkaTemplate<String, EventEnvelope> kafka;
    @Autowired ConcurrentKafkaListenerContainerFactory<Object, Object> pabrik;
    @Autowired PemrosesEvent layanan;

    private final List<ConcurrentMessageListenerContainer<Object, Object>> berjalan = new ArrayList<>();

    @BeforeEach
    void bersihkan() {
        jdbc.execute("TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY");
    }

    @AfterEach
    void hentikan() {
        berjalan.forEach(ConcurrentMessageListenerContainer::stop);
        berjalan.clear();
    }

    String bootstrap() {
        return String.join(",", props.getBootstrapServers());
    }

    /** Topik baru dengan nama unik, ditambah topik .DLQ dengan jumlah partisi sama. */
    String topikBaru(int partisi) {
        String nama = "t-" + UUID.randomUUID().toString().substring(0, 8);
        admin.createOrModifyTopics(new NewTopic(nama, partisi, (short) 1), new NewTopic(nama + ".DLQ", partisi, (short) 1));
        return nama;
    }

    String groupBaru() {
        return "g-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** Consumer aplikasi (pabrik yang sama dengan produksi: deserializer, ack manual, error handler) di topik dan group tes ini. */
    void mulaiKonsumen(String topik, String group) {
        ConcurrentMessageListenerContainer<Object, Object> c = pabrik.createContainer(topik);
        c.getContainerProperties().setGroupId(group);
        c.getContainerProperties().setMessageListener((AcknowledgingMessageListener<Object, Object>) (rec, ack) -> {
            layanan.proses((EventEnvelope) rec.value());
            ack.acknowledge();
        });
        c.start();
        berjalan.add(c);
    }

    void kirim(String topik, String orderId) throws Exception {
        kafka.send(topik, orderId, EventEnvelope.orderCreated(new OrderCreatedEvent(orderId, "c-1", 25_000), 1)).get();
    }

    void kirimMentah(String topik, String key, String isi) throws Exception {
        try (KafkaProducer<String, String> p = new KafkaProducer<>(Map.<String, Object>of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class, ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class))) {
            p.send(new ProducerRecord<>(topik, key, isi)).get();
        }
    }

    /** Jumlah offset yang sudah di-commit group pada topik (semua partisi dijumlahkan). */
    long terkomit(String group, String topik) {
        try (AdminClient a = AdminClient.create(Map.<String, Object>of("bootstrap.servers", bootstrap()))) {
            Map<TopicPartition, OffsetAndMetadata> m = a.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata().get();
            return m.entrySet().stream().filter(e -> e.getKey().topic().equals(topik)).mapToLong(e -> e.getValue().offset()).sum();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Jumlah record yang pernah masuk ke topik (offset akhir semua partisi, tanpa membaca isinya). */
    long akhir(String topik) {
        try (AdminClient a = AdminClient.create(Map.<String, Object>of("bootstrap.servers", bootstrap()))) {
            var partisi = a.describeTopics(List.of(topik)).allTopicNames().get().get(topik).partitions();
            Map<TopicPartition, OffsetSpec> minta = new java.util.HashMap<>();
            partisi.forEach(p -> minta.put(new TopicPartition(topik, p.partition()), OffsetSpec.latest()));
            return a.listOffsets(minta).all().get().values().stream().mapToLong(ListOffsetsResult.ListOffsetsResultInfo::offset).sum();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    long baris(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    /** Membaca topik dari awal dengan group baru (tidak mengganggu siapa pun) sampai minimal jumlah record atau batas waktu. */
    List<ConsumerRecord<String, String>> baca(String topik, int minimal) {
        Map<String, Object> p = props.buildConsumerProperties();
        p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap());
        p.put(ConsumerConfig.GROUP_ID_CONFIG, groupBaru());
        p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<ConsumerRecord<String, String>> hasil = new ArrayList<>();
        try (Consumer<String, String> c = new DefaultKafkaConsumerFactory<String, String>(p).createConsumer()) {
            c.subscribe(List.of(topik));
            long batas = System.currentTimeMillis() + 15_000;
            while (hasil.size() < minimal && System.currentTimeMillis() < batas) {
                KafkaTestUtils.getRecords(c, Duration.ofSeconds(1)).forEach(hasil::add);
            }
        }
        return hasil;
    }
}
