package lab.idp.toko;

import java.math.BigDecimal;

public record Produk(long id, String nama, BigDecimal harga, long terjual) {
}
