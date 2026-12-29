package lab.idp.toko;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Mencatat request yang lebih lama dari 800 milidetik ke log.
@Component
public class CatatLambat extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        long mulai = System.nanoTime();
        chain.doFilter(request, response);
        long ms = (System.nanoTime() - mulai) / 1_000_000;
        if (ms > 800) {
            System.out.println("LAMBAT " + ms + " ms " + request.getRequestURI());
        }
    }
}
