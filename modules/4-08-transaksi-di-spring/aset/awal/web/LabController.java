package lab.idp.toko.web;

import java.util.List;
import java.util.Map;
import lab.idp.toko.checkout.CheckoutRequest;
import lab.idp.toko.checkout.CheckoutService;
import lab.idp.toko.checkout.PembayaranDitolakException;
import lab.idp.toko.checkout.StokHabisException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Pintu HTTP untuk lab. Kontraknya (URL, status) tidak boleh berubah.
@RestController
public class LabController {

    private final CheckoutService checkout;

    LabController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> satu(@RequestBody CheckoutRequest req) throws StokHabisException {
        return Map.of("orderId", checkout.checkout(req));
    }

    @PostMapping("/checkout/banyak")
    CheckoutService.Hasil banyak(@RequestBody List<CheckoutRequest> daftar) {
        return checkout.checkoutBanyak(daftar);
    }

    @ExceptionHandler(StokHabisException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> stok(Exception e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(PembayaranDitolakException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    Map<String, String> bayar(Exception e) {
        return Map.of("error", e.getMessage());
    }
}
