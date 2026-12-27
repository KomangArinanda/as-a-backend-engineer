package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

/** Unit test producer: KafkaTemplate di-mock. Membuktikan argumen send, bukan apa yang sampai di broker. */
class ProduserControllerTest {

    @SuppressWarnings("unchecked")
    KafkaTemplate<String, EventEnvelope> kafka = mock(KafkaTemplate.class);

    @Test
    void satu_send_per_order_dengan_key_orderId() throws Exception {
        when(kafka.send(anyString(), anyString(), any(EventEnvelope.class))).thenReturn(CompletableFuture.completedFuture(null));
        new ProduserController(kafka).kirim("t-1", 3, 1, 0, 0);
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(kafka, times(3)).send(eq("t-1"), key.capture(), any(EventEnvelope.class));
        assertThat(key.getAllValues()).containsExactly("o-00001", "o-00002", "o-00003");
    }
}
