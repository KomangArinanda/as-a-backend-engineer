package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Pesanan. Objek berubah (mutable): status dan referensi bayar diubah oleh OrderService. */
public class Pesanan {

    public enum Status { BARU, DIBAYAR, DIKIRIM, DIBATALKAN, GAGAL_BAYAR }

    private Long id;
    private final String pelanggan;
    private final List<HitungOrder.Item> items;
    private final BigDecimal total;
    private final Instant dibuatPada;
    private Status status = Status.BARU;
    private String referensiBayar;

    public Pesanan(String pelanggan, List<HitungOrder.Item> items, BigDecimal total, Instant dibuatPada) {
        this.pelanggan = pelanggan;
        this.items = List.copyOf(items);
        this.total = total;
        this.dibuatPada = dibuatPada;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPelanggan() { return pelanggan; }
    public List<HitungOrder.Item> getItems() { return items; }
    public BigDecimal getTotal() { return total; }
    public Instant getDibuatPada() { return dibuatPada; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getReferensiBayar() { return referensiBayar; }
    public void setReferensiBayar(String referensiBayar) { this.referensiBayar = referensiBayar; }
}
