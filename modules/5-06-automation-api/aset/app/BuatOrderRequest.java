package lab.idp.toko;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record BuatOrderRequest(
        @NotNull @Positive Long customerId,
        @NotEmpty @Valid List<ItemRequest> items) {

    public record ItemRequest(
            @NotBlank String produk,
            @Min(1) int jumlah,
            @NotNull @DecimalMin("0.00") BigDecimal harga) {
    }
}
