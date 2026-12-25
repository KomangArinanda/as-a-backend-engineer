package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@Tag("B1")
class B1ServiceTest {

    @Mock OrderRepository orders;
    @Mock CustomerRepository customers;
    @Mock PaymentClient payment;
    @Spy Clock clock = Clock.fixed(Instant.parse("2026-01-05T03:00:00Z"), ZoneOffset.UTC);
    @InjectMocks OrderService service;

    @Test
    void subtotalTepatDiBatas_mendapatDiskon() {
        given(customers.findById(1L)).willReturn(Optional.of(new Customer("a@mail.test", "A")));
        given(orders.save(any(Order.class))).willAnswer(i -> i.getArgument(0));
        var req = new BuatOrderRequest(1L, List.of(new BuatOrderRequest.ItemRequest("Laptop", 1, new BigDecimal("500000.00"))));

        assertThat(service.buat(req).total()).isEqualByComparingTo("450000.00");
    }
}
