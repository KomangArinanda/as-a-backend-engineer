package lab.idp.toko.latihan;

import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/** Pendukung latihan K3 sampai K6: decoder dari K2 dan pemetaan klaim roles. */
@Configuration
class DasarJwt {

    @Bean
    JwtDecoder decoder(@Value("${app.jwt.secret}") String rahasia) {
        var kunci = new SecretKeySpec(rahasia.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var d = NimbusJwtDecoder.withSecretKey(kunci).macAlgorithm(MacAlgorithm.HS256).build();
        d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("https://auth.lab.idp"),
                new JwtClaimValidator<List<String>>("aud", a -> a != null && a.contains("toko-api")),
                new JwtClaimValidator<Object>("exp", e -> e != null)));
        return d;
    }

    @Bean
    JwtAuthenticationConverter peran() {
        var dari = new JwtGrantedAuthoritiesConverter();
        dari.setAuthoritiesClaimName("roles");
        dari.setAuthorityPrefix("ROLE_");
        var hasil = new JwtAuthenticationConverter();
        hasil.setJwtGrantedAuthoritiesConverter(dari);
        return hasil;
    }
}
