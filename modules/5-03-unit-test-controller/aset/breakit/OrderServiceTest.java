package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit test service yang sehat. Ia tidak tahu apa pun tentang JSON atau HTTP. */
class OrderServiceTest {

    private final OrderService service = new OrderService(mock(PaymentClient.class));

    private BuatOrderRequest req() {
        return new BuatOrderRequest(7L,
                List.of(new BuatOrderRequest.ItemRequest("A1", 2, new BigDecimal("25000.50"))));
    }

    @Test
    void totalDihitungDariItem() {
        Order o = service.buat(req());
        assertThat(o.total()).isEqualByComparingTo("50001.00");
        assertThat(o.status()).isEqualTo(StatusOrder.BARU);
    }

    @Test
    void cariYangTidakAdaMelemparExceptionDomain() {
        assertThatThrownBy(() -> service.cari(999L)).isInstanceOf(OrderTidakDitemukanException.class);
    }

    @Test
    void bayarDuaKaliDitolak() {
        Order o = service.buat(req());
        service.bayar(o.id());
        assertThatThrownBy(() -> service.bayar(o.id())).isInstanceOf(StatusTidakValidException.class);
    }
}
