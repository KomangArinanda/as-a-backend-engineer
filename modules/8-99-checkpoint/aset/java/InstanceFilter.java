package lab.idp.toko;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Menandai instance yang menjawab, mencatat request, dan meniru instance yang sedang sakit. */
@Component
class InstanceFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger("jejak");
    private final String instance;
    private final AlatLab alat;

    InstanceFilter(@Value("${INSTANCE:lokal}") String instance, AlatLab alat) {
        this.instance = instance;
        this.alat = alat;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("X-Instance", instance);
        try {
            if (alat.sakit && !req.getRequestURI().startsWith("/admin/")) {
                res.setStatus(503);
                return;
            }
            chain.doFilter(req, res);
        } finally {
            log.info("id={} {} {} status={}", req.getHeader("X-Request-Id"),
                    req.getMethod(), req.getRequestURI(), res.getStatus());
        }
    }
}
