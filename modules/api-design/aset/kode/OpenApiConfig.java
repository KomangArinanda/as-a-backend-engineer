package lab.idp.papan.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI dokumen() {
        // TODO tahap 4: isi judul, versi kontrak, dan penjelasan singkat API Anda
        return new OpenAPI().info(new Info());
    }
}
