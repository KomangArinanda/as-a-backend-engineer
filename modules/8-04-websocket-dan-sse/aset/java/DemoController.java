package lab.idp.toko;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Stream latihan konsep: format SSE ditulis mentah supaya terlihat apa adanya. */
@RestController
public class DemoController {

    @GetMapping("/api/demo/alir")
    public void alir(HttpServletResponse res,
            @RequestHeader(value = "Last-Event-ID", defaultValue = "0") int terakhir,
            @RequestParam(value = "abaikan", defaultValue = "false") boolean abaikan) throws IOException {
        int mulai = abaikan ? 4 : terakhir + 1;
        var out = stream(res);
        tulis(out, "retry: 3000\n\n");
        for (int i = mulai; i <= 5; i++) {
            tulis(out, "id: " + i + "\nevent: langkah\ndata: langkah-" + i + "\n\n");
            tidur(300);
        }
    }

    @GetMapping("/api/demo/diam")
    public void diam(HttpServletResponse res, @RequestParam("jeda") int jeda,
            @RequestParam(value = "detak", defaultValue = "0") int detak) throws IOException {
        var out = stream(res);
        tulis(out, "data: mulai\n\n");
        for (int s = 1; s <= jeda; s++) {
            tidur(1000);
            if (detak > 0 && s % detak == 0) tulis(out, ": detak\n\n");
        }
        tulis(out, "data: selesai\n\n");
    }

    private static ServletOutputStream stream(HttpServletResponse res) throws IOException {
        res.setContentType("text/event-stream");
        return res.getOutputStream();
    }

    private static void tulis(ServletOutputStream out, String teks) throws IOException {
        out.write(teks.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static void tidur(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
