package lab.idp.toko;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
class AwalControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean OrderService service;

    @Test
    void buatOrderValid_201DenganLocation() throws Exception {
        given(service.buat(org.mockito.ArgumentMatchers.any())).willReturn(new OrderResponse(5L, "ORD-5", "BARU",
                new BigDecimal("50000.00"), Instant.parse("2026-01-05T03:00:00Z"), null, List.of()));

        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":2,\"harga\":25000.00}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/orders/5"))
                .andExpect(jsonPath("$.status").value("BARU"));
    }

    @Test
    void orderTidakAda_404() throws Exception {
        given(service.cari(99L)).willThrow(new DataTidakDitemukanException("Order", 99L));

        mvc.perform(get("/orders/99")).andExpect(status().isNotFound());
    }
}
