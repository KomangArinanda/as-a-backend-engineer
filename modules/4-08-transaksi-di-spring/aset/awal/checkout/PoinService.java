package lab.idp.toko.checkout;

import java.math.BigDecimal;
import lab.idp.toko.repository.PoinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Fitur bonus: kalau gagal, order TIDAK boleh ikut gagal.
@Service
public class PoinService {

    private final PoinRepository poin;

    PoinService(PoinRepository poin) {
        this.poin = poin;
    }

    @Transactional
    public void tambah(Long customerId, BigDecimal total) {
        poin.tambah(customerId, total.intValue() / 1000);
        // Simulasi: layanan loyalitas menolak pelanggan 3, sesudah poin sempat ditulis.
        if (customerId == 3) {
            throw new IllegalStateException("akun poin dibekukan");
        }
    }
}
