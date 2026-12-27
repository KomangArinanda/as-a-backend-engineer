package lab.idp.checkout;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Unit test: tanpa Spring, tanpa broker, tanpa database. Hanya cabang logika PemrosesEvent. */
class PemrosesEventTest {
    JdbcClient db = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    DedupRepo dedup = mock(DedupRepo.class);
    PemrosesEvent proses = new PemrosesEvent(db, dedup, mock(JejakLab.class));

    PemrosesEventTest() {
        proses.group = "g-unit";
        proses.mode = "unique";
    }

    EventEnvelope event(String orderId) {
        return EventEnvelope.orderCreated(new OrderCreatedEvent(orderId, "c-1", 25_000), 1);
    }

    @Test
    void event_baru_menulis_efek() {
        EventEnvelope e = event("o-1");
        when(dedup.catatJikaBaru("g-unit", UUID.fromString(e.eventId()))).thenReturn(1);
        proses.proses(e);
        verify(db).sql(contains("INSERT INTO fulfillment"));
    }

    @Test
    void event_duplikat_tidak_menulis_efek() {
        EventEnvelope e = event("o-1");
        when(dedup.catatJikaBaru("g-unit", UUID.fromString(e.eventId()))).thenReturn(0);
        proses.proses(e);
        verifyNoInteractions(db);
    }

    @Test
    void order_sama_selalu_menghasilkan_eventId_sama() {
        assertThat(event("o-1").eventId()).isEqualTo(event("o-1").eventId()).isNotEqualTo(event("o-2").eventId());
    }
}
