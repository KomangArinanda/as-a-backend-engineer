package lab.idp.bayar;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class PaymentController {

    private final PaymentService service;

    PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/orders/{id}/pay")
    ResponseEntity<PaymentService.Payment> pay(@PathVariable String id, @RequestParam long amount) {
        var p = service.pay(id, amount);
        int status = switch (p.status()) {
            case "PAID" -> 200;
            case "DECLINED" -> 422;
            default -> 202;
        };
        return ResponseEntity.status(status).body(p);
    }

    @GetMapping("/orders/{id}")
    ResponseEntity<PaymentService.Payment> get(@PathVariable String id) {
        return ResponseEntity.of(service.find(id));
    }

    @GetMapping("/ping")
    String ping() {
        return "pong\n";
    }
}
