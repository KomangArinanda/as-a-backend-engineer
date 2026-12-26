package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tes service gaya 5-02: semua kolaborator di-mock. Hijau pada kode benar maupun kode sabotase. */
class OrderServiceCheckoutTest {

    OrderRepository orders = mock(OrderRepository.class);
    CustomerRepository customers = mock(CustomerRepository.class);
    PaymentClient payment = mock(PaymentClient.class);
    OrderService service;

    @BeforeEach
    void siap() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        service = new OrderService(orders, customers, payment, clock);
        when(customers.findById(1L)).thenReturn(Optional.of(new Customer("a@mail.test", "A")));
        when(orders.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));
    }

    private BuatOrderRequest req() {
        return new BuatOrderRequest(1L, List.of(new BuatOrderRequest.ItemRequest("Kopi", 2, new BigDecimal("25000.00"))));
    }

    @Test
    void checkoutSukses_statusDibayar() {
        when(payment.tagih(anyString(), any())).thenReturn("PAY-1");

        OrderResponse r = service.checkout(req());

        assertThat(r.status()).isEqualTo("DIBAYAR");
        assertThat(r.paymentRef()).isEqualTo("PAY-1");
    }

    @Test
    void pembayaranGagal_melemparException() {
        when(payment.tagih(anyString(), any())).thenThrow(new PembayaranGagalException("x", true, null));

        assertThatThrownBy(() -> service.checkout(req())).isInstanceOf(PembayaranGagalException.class);
    }
}
