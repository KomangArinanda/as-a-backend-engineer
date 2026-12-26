package lab.idp.bayar;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    public record Payment(String orderId, long amount, String status, String chargeId) {}

    private final JdbcClient jdbc;
    private final PaymentGateway gateway;

    PaymentService(JdbcClient jdbc, PaymentGateway gateway) {
        this.jdbc = jdbc;
        this.gateway = gateway;
    }

    @Transactional
    public Payment pay(String orderId, long amount) {
        jdbc.sql("insert into payments (order_id, amount, status) values (?, ?, 'PENDING') "
                        + "on conflict (order_id) do nothing")
                .params(orderId, amount).update();
        var charge = gateway.charge(orderId, amount);
        jdbc.sql("update payments set status = 'PAID', charge_id = ? where order_id = ?")
                .params(charge.chargeId(), orderId).update();
        return find(orderId).orElseThrow();
    }

    public Optional<Payment> find(String orderId) {
        return jdbc.sql("select order_id, amount, status, charge_id from payments where order_id = ?")
                .param(orderId).query(Payment.class).optional();
    }
}
