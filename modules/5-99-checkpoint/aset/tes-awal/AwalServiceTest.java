package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AwalServiceTest {

    @Mock OrderRepository orders;
    @Mock CustomerRepository customers;
    @Mock PaymentClient payment;
    @Spy Clock clock = Clock.fixed(Instant.parse("2026-01-05T03:00:00Z"), ZoneOffset.UTC);
    @InjectMocks OrderService service;

    @Test
    void subtotalDiBawahBatas_tanpaDiskon() {
        given(customers.findById(1L)).willReturn(Optional.of(new Customer("a@mail.test", "A")));
        given(orders.save(any(Order.class))).willAnswer(i -> i.getArgument(0));
        var req = new BuatOrderRequest(1L, List.of(new BuatOrderRequest.ItemRequest("Kopi", 2, new BigDecimal("25000.00"))));

        OrderResponse r = service.buat(req);

        assertThat(r.total()).isEqualByComparingTo("50000.00");
        assertThat(r.status()).isEqualTo("BARU");
    }

    @Test
    void batalDuaKali_ditolak() {
        Order o = new Order("ORD-1", new Customer("a@mail.test", "A"), BigDecimal.TEN, Instant.parse("2026-01-05T00:00:00Z"));
        o.batalkan();
        given(orders.findById(7L)).willReturn(Optional.of(o));

        assertThatThrownBy(() -> service.batal(7L)).isInstanceOf(StatusTidakValidException.class);
    }
}
