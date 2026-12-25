package lab.idp.gerbang;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LaporanController {

    private final String baseUrl;

    public LaporanController(@Value("${app.laporan.base-url:https://laporan.staging.payment.id}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @GetMapping("/laporan")
    public Map<String, String> laporan() {
        return Map.of("baseUrl", baseUrl);
    }
}
