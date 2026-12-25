package lab.idp.toko;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Tes controller yang memuat SELURUH aplikasi. Sengaja salah level. */
@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerPenuhTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    OrderService service;

    @Test
    void tidakAda_404() throws Exception {
        given(service.cari(999L)).willThrow(new OrderTidakDitemukanException(999L));

        mvc.perform(get("/orders/999")).andExpect(status().isNotFound());
    }
}
