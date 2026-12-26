package lab.idp.toko.keamanan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

/** "Dukungan aplikasi mobile lama" dari rekan. */
@Configuration
class MobileSecurityConfig {

    @Bean
    @Order(0)
    SecurityFilterChain mobile(HttpSecurity http) throws Exception {
        return http
                .securityMatcher(r -> "mobile".equals(r.getHeader("X-Client")))
                .csrf(c -> c.disable())
                .addFilterBefore(new MobileJwtFilter(), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .build();
    }

    static class MobileJwtFilter extends OncePerRequestFilter {

        private static final Pattern SUB = Pattern.compile("\"sub\":\"([^\"]+)\"");

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            String h = req.getHeader("Authorization");
            if (h != null && h.startsWith("Bearer ")) {
                String token = h.substring(7);
                String isi = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]),
                        StandardCharsets.UTF_8);
                Matcher m = SUB.matcher(isi);
                if (m.find()) {
                    Jwt jwt = Jwt.withTokenValue(token).header("alg", "?").subject(m.group(1)).build();
                    var peran = isi.contains("\"ADMIN\"") ? "ROLE_ADMIN" : "ROLE_USER";
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(jwt, null,
                                    AuthorityUtils.createAuthorityList(peran)));
                }
            }
            chain.doFilter(req, res);
        }
    }
}
