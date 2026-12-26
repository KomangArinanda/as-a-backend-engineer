package lab.idp.toko.order;

import java.math.BigDecimal;

public record Order(long id, long customerId, String item, BigDecimal total) {}
