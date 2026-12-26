package lab.idp.toko.tinjau;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Bahan tinjauan. Jangan dipakai. */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String SECRET = "rahasia123";

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String token = req.getHeader("Authorization");
        if (token == null) {
            token = req.getParameter("token");
        }
        try {
            if (token != null) {
                token = token.replace("Bearer ", "");
                log.info("token masuk: {}", token);
                String[] bagian = token.split("\\.");
                String header = decode(bagian[0]);
                String isi = decode(bagian[1]);
                boolean sah = header.contains("\"none\"") || sign(bagian[0] + "." + bagian[1]).equals(bagian[2]);
                if (!sah) {
                    log.warn("signature salah, seharusnya {}", sign(bagian[0] + "." + bagian[1]));
                    if (req.getHeader("X-Debug") == null) {
                        res.sendError(401, "signature salah untuk " + isi);
                        return;
                    }
                }
                List<SimpleGrantedAuthority> peran = new ArrayList<>();
                peran.add(new SimpleGrantedAuthority("ROLE_" + ambil(isi, "role", "USER")));
                if (req.getParameter("role") != null) {
                    peran.add(new SimpleGrantedAuthority("ROLE_" + req.getParameter("role")));
                }
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(ambil(isi, "sub", "anonim"), null, peran));
            }
        } catch (Exception e) {
            log.error("gagal memeriksa token", e);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("tamu", null,
                            List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        }
        chain.doFilter(req, res);
    }

    private static String decode(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String ambil(String json, String nama, String bawaan) {
        Matcher m = Pattern.compile("\"" + nama + "\":\"([^\"]+)\"").matcher(json);
        return m.find() ? m.group(1) : bawaan;
    }
}
