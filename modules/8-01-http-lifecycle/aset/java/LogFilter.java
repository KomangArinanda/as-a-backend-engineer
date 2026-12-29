package lab.idp.toko;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class LogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger("jejak");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long mulai = System.nanoTime();
        try {
            chain.doFilter(req, res);
        } finally {
            log.info("id={} {} {} if-none-match={} status={} ms={}",
                    req.getHeader("X-Request-Id"), req.getMethod(), req.getRequestURI(),
                    req.getHeader("If-None-Match"), res.getStatus(), (System.nanoTime() - mulai) / 1_000_000);
        }
    }
}
