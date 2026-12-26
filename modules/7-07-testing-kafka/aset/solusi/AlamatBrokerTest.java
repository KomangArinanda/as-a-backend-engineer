package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AlamatBrokerTest extends DasarTes {
    @Test
    void alamat_di_properti_sama_dengan_container() {
        assertThat(props.getBootstrapServers()).containsExactly(KAFKA.getBootstrapServers());
    }
}
