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

@Component
class InstanceFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger("jejak");
    private final String instance;

    InstanceFilter(@Value("${INSTANCE:lokal}") String instance) {
        this.instance = instance;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("X-Instance", instance);
        try {
            chain.doFilter(req, res);
        } finally {
            log.info("id={} {} {} status={}", req.getHeader("X-Request-Id"),
                    req.getMethod(), req.getRequestURI(), res.getStatus());
        }
    }
}
