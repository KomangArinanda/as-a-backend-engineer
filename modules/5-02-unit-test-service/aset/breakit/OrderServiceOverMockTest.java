package lab.idp.toko;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import lab.idp.toko.HitungOrder.Item;
import lab.idp.toko.PaymentClient.PembayaranGagalException;
import lab.idp.toko.Pesanan.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Tes "lengkap" dari rekan: semua dipanggil, semua di-verify, semua hijau. */
@ExtendWith(MockitoExtension.class)
class OrderServiceOverMockTest {

    @Mock OrderRepository repo;
    @Mock PaymentClient payment;
    @Mock HitungOrder hitung;
    OrderService service;
    List<Item> items = List.of(new Item("A", new BigDecimal("250000"), 2));
    Instant sekarang = Instant.parse("2026-03-01T10:00:00Z");

    @BeforeEach
    void siap() {
        service = new OrderService(repo, payment, hitung, Clock.fixed(sekarang, ZoneOffset.UTC));
    }

    Pesanan pesanan(Status status) {
        var p = new Pesanan("budi", items, new BigDecimal("475000.00"), sekarang);
        p.setStatus(status);
        p.setReferensiBayar("REF-7");
        return p;
    }

    @Test
    void buat_menghitungTotalLaluMenyimpan() {
        when(hitung.total(items)).thenReturn(new BigDecimal("475000.00"));
        when(repo.stok("A")).thenReturn(10);

        service.buat("budi", items);

        verify(hitung).total(items);
        verify(repo).ubahStok(anyString(), anyInt());
        verify(repo).simpan(any(Pesanan.class));
    }

    @Test
    void bayar_memanggilPaymentLaluMenyimpan() {
        var p = pesanan(Status.BARU);
        when(repo.cariById(7)).thenReturn(Optional.of(p));
        when(payment.charge(anyLong(), any())).thenReturn("REF-7");

        service.bayar(7);

        verify(payment).charge(anyLong(), any());
        verify(repo).simpan(any(Pesanan.class));
    }

    @Test
    void bayarGagal_mengompensasiLaluMenyimpan() {
        var p = pesanan(Status.BARU);
        when(repo.cariById(7)).thenReturn(Optional.of(p));
        when(payment.charge(anyLong(), any())).thenThrow(new PembayaranGagalException("ditolak"));

        service.bayar(7);

        verify(repo).ubahStok(anyString(), anyInt());
        verify(repo).simpan(any(Pesanan.class));
    }

    @Test
    void batalSetelahBayar_merefundLaluMenyimpan() {
        var p = pesanan(Status.DIBAYAR);
        when(repo.cariById(7)).thenReturn(Optional.of(p));

        service.batal(7);

        verify(payment).refund(anyString());
        verify(repo).ubahStok(anyString(), anyInt());
        verify(repo).simpan(any(Pesanan.class));
    }
}
