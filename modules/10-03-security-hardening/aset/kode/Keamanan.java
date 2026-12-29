package lab.idp.toko;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class Keamanan {

    // Aturan untuk API. Pemanggil membawa username dan password di tiap request (tanpa cookie).
    @Bean
    @Order(1)
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .authorizeHttpRequests(a -> a.requestMatchers("/api/admin/**").permitAll().anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(c -> c.disable())
            .cors(c -> c.configurationSource(cors()))
            // ISI 5: header keamanan.
            .headers(h -> h.disable());
        return http.build();
    }

    // Aturan untuk halaman web. Browser login sekali, lalu mengirim cookie otomatis.
    @Bean
    @Order(2)
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a.requestMatchers("/error").permitAll().anyRequest().authenticated())
            .formLogin(Customizer.withDefaults())
            // ISI 7: pelindung CSRF.
            .csrf(c -> c.disable());
        return http.build();
    }

    // Aturan CORS: web mana yang boleh membaca jawaban API lewat browser.
    private CorsConfigurationSource cors() {
        CorsConfiguration c = new CorsConfiguration();
        // ISI 6: hanya web toko di http://localhost:5173 yang seharusnya diizinkan.
        c.setAllowedOriginPatterns(List.of("*"));
        c.setAllowedMethods(List.of("GET", "POST"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        c.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/api/**", c);
        return s;
    }

    @Bean
    UserDetailsService pengguna(@Value("${lab.sandi}") String sandi) {
        return new InMemoryUserDetailsManager(
                User.withUsername("budi").password("{noop}" + sandi).roles("USER").build(),
                User.withUsername("sari").password("{noop}" + sandi).roles("USER").build());
    }
}
