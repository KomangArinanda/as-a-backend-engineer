package lab.idp.toko.web;

import java.util.List;
import lab.idp.toko.entity.AuditLog;
import lab.idp.toko.repository.AuditLogRepository;
import lab.idp.toko.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Konfirmasi pembayaran massal: tandai order PAID, catat audit per order.
@RestController
class KonfirmasiController {

    private final KonfirmasiService service;

    KonfirmasiController(KonfirmasiService service) {
        this.service = service;
    }

    @PostMapping("/konfirmasi")
    int konfirmasi(@RequestBody List<Long> ids) {
        return service.konfirmasi(ids);
    }
}

@Service
class KonfirmasiService {

    private final OrderRepository orders;
    private final CatatanService catatan;

    KonfirmasiService(OrderRepository orders, CatatanService catatan) {
        this.orders = orders;
        this.catatan = catatan;
    }

    @Transactional
    public int konfirmasi(List<Long> ids) {
        for (Long id : ids) {
            orders.findById(id).orElseThrow().ubahStatus("PAID");
            periksaKeBank();
            catatan.catat("KONFIRMASI", "order " + id);
        }
        return ids.size();
    }

    // Pura-pura memanggil bank.
    private void periksaKeBank() {
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}

@Service
class CatatanService {

    private final AuditLogRepository logs;

    CatatanService(AuditLogRepository logs) {
        this.logs = logs;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void catat(String aksi, String detail) {
        logs.save(new AuditLog(aksi, detail));
    }
}
