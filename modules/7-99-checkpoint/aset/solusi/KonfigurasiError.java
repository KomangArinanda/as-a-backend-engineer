package lab.idp.checkout;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** Penanganan error consumer (7-06): tiga percobaan ulang dengan backoff, lalu dead letter ke <topik>.DLQ. */
@Configuration
class KonfigurasiError {

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template, KafkaProperties props) {
        ExponentialBackOff backOff = new ExponentialBackOff(500, 2.0);
        backOff.setMaxElapsedTime(3500); // 0,5 + 1 + 2 detik: tiga percobaan ulang sesudah percobaan pertama
        DefaultErrorHandler handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(templates(template, props),
                (r, e) -> new TopicPartition(r.topic() + ".DLQ", r.partition())), backOff);
        handler.setCommitRecovered(true); // ack manual: tanpa ini offset record yang dilewati tidak ter-commit
        handler.addNotRetryableExceptions(DataTidakValidException.class); // kegagalan permanen: langsung menyerah
        return handler;
    }

    /** Record yang gagal dideserialisasi masih byte[]: kirim lewat template ByteArraySerializer, sisanya lewat template JSON. */
    private static Map<Class<?>, KafkaOperations<?, ?>> templates(KafkaTemplate<Object, Object> json, KafkaProperties props) {
        var mentah = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props.buildProducerProperties(),
                new StringSerializer(), new ByteArraySerializer()));
        Map<Class<?>, KafkaOperations<?, ?>> peta = new LinkedHashMap<>();
        peta.put(byte[].class, mentah);
        peta.put(Object.class, json);
        return peta;
    }
}
