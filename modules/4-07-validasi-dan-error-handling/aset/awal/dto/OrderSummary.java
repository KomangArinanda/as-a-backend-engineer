package lab.idp.toko.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderSummary(Long id, String orderNo, String customerName, String status,
        BigDecimal totalAmount, OffsetDateTime createdAt) {}
