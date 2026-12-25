package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/** Tes B3 di level yang salah: repository di-mock, jadi query yang rusak tidak pernah dijalankan. */
@ExtendWith(MockitoExtension.class)
class B3SalahLevelServiceTest {

    @Mock OrderRepository orders;
    @Mock CustomerRepository customers;
    @Mock PaymentClient payment;
    @Spy Clock clock = Clock.fixed(Instant.parse("2026-01-05T03:00:00Z"), ZoneOffset.UTC);
    @InjectMocks OrderService service;

    @Test
    void orderKadaluarsaDibatalkan() {
        Order lama = new Order("ORD-1", new Customer("a@mail.test", "A"), BigDecimal.TEN, Instant.parse("2026-01-01T00:00:00Z"));
        given(orders.cariBaruSebelum(Instant.parse("2026-01-04T03:00:00Z"))).willReturn(List.of(lama));

        assertThat(service.batalkanKadaluarsa()).isEqualTo(1);
        assertThat(lama.getStatus()).isEqualTo(Order.Status.DIBATALKAN);
    }
}
