package lab.idp.toko;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Menghitung total pesanan. Kelas murni: tanpa Spring, tanpa database, tanpa jam.
 * Diskon bertingkat dari subtotal: di bawah 500.000 tidak ada, mulai 500.000 sebesar 5%,
 * mulai 1.000.000 sebesar 10%. Semua uang berskala 2 dan dibulatkan HALF_UP.
 */
public class HitungOrder {

    public record Item(String kode, BigDecimal harga, int jumlah) {
        public Item {
            if (harga == null || harga.signum() < 0) {
                throw new IllegalArgumentException("harga tidak boleh negatif");
            }
            if (jumlah <= 0) {
                throw new IllegalArgumentException("jumlah harus lebih dari nol");
            }
        }
    }

    private static final BigDecimal BATAS_10_PERSEN = new BigDecimal("1000000");
    private static final BigDecimal BATAS_5_PERSEN = new BigDecimal("500000");

    public BigDecimal subtotal(List<Item> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("order kosong");
        }
        BigDecimal jumlah = BigDecimal.ZERO;
        for (Item item : items) {
            jumlah = jumlah.add(item.harga().multiply(BigDecimal.valueOf(item.jumlah())));
        }
        return jumlah.setScale(2, RoundingMode.HALF_UP);
    }

    public int persenDiskon(BigDecimal subtotal) {
        if (subtotal.compareTo(BATAS_10_PERSEN) >= 0) {
            return 10;
        }
        if (subtotal.compareTo(BATAS_5_PERSEN) >= 0) {
            return 5;
        }
        return 0;
    }

    public BigDecimal diskon(BigDecimal subtotal) {
        return subtotal.multiply(BigDecimal.valueOf(persenDiskon(subtotal)))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal total(List<Item> items) {
        BigDecimal sub = subtotal(items);
        return sub.subtract(diskon(sub));
    }
}
