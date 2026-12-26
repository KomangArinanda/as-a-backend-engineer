package lab.idp.checkout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;

/**
 * Penanganan error consumer untuk lab 7-06. lab.retry memilih:
 * bawaan (tanpa bean, DefaultErrorHandler bawaan Spring Boot), blocking (backoff, tanpa DLQ), dlq (backoff, lalu DLQ),
 * topik (retry topic, lihat PemrosesPesananRetry). Dua mode tengah dibuat di sini, bertahap di K2 dan K3.
 */
@Configuration
class KonfigurasiError {

    @Bean
    @ConditionalOnExpression("'${lab.retry:bawaan}'.equals('blocking') or '${lab.retry:bawaan}'.equals('dlq')")
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        throw new UnsupportedOperationException("TODO(lab): ExponentialBackOff dari lab.backoff-* (K2), DeadLetterPublishingRecoverer dan setCommitRecovered(true) (K3)");
    }
}
