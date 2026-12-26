package lab.idp.checkout;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * Penanganan error consumer untuk lab 7-06. lab.retry memilih:
 * bawaan (tanpa bean, DefaultErrorHandler bawaan Spring Boot), blocking (backoff, tanpa DLQ), dlq (backoff, lalu DLQ),
 * topik (retry topic, lihat PemrosesPesananRetry).
 */
@Configuration
class KonfigurasiError {

    @Bean
    @ConditionalOnExpression("'${lab.retry:bawaan}'.equals('blocking') or '${lab.retry:bawaan}'.equals('dlq')")
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template, KafkaProperties props,
                                     @Value("${lab.retry}") String mode,
                                     @Value("${lab.backoff-awal-ms:1000}") long awalMs,
                                     @Value("${lab.backoff-faktor:2.0}") double faktor,
                                     @Value("${lab.backoff-total-ms:7000}") long totalMs) {
        ExponentialBackOff backOff = new ExponentialBackOff(awalMs, faktor);
        backOff.setMaxElapsedTime(totalMs); // 1s + 2s + 4s = 7s: tiga percobaan ulang sesudah percobaan pertama
        DefaultErrorHandler handler = mode.equals("dlq")
                ? new DefaultErrorHandler(new DeadLetterPublishingRecoverer(templates(template, props),
                        (r, e) -> new TopicPartition(r.topic() + ".DLQ", r.partition())), backOff)
                : new DefaultErrorHandler(backOff);
        handler.setCommitRecovered(true); // ack manual: tanpa ini offset record yang dilewati tidak ter-commit kalau ia record terakhir
        handler.addNotRetryableExceptions(DataTidakValidException.class); // kegagalan permanen: langsung menyerah
        return handler;
    }

    /**
     * Record yang gagal dideserialisasi masih berupa byte[]: serializer JSON akan mengubahnya menjadi string base64.
     * Jadi byte[] dikirim lewat template ByteArraySerializer, semua tipe lain lewat template JSON bawaan.
     */
    private static Map<Class<?>, KafkaOperations<?, ?>> templates(KafkaTemplate<Object, Object> json, KafkaProperties props) {
        var mentah = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props.buildProducerProperties(),
                new StringSerializer(), new ByteArraySerializer()));
        Map<Class<?>, KafkaOperations<?, ?>> peta = new LinkedHashMap<>();
        peta.put(byte[].class, mentah);
        peta.put(Object.class, json);
        return peta;
    }
}
