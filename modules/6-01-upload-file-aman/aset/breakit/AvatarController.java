package lab.idp.berkas.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@RestController
class AvatarController {

    @PostMapping("/api/v1/avatar")
    ResponseEntity<String> unggah(@RequestParam("file") MultipartFile file) throws IOException {
        String tipe = file.getContentType();
        if (tipe == null || !tipe.startsWith("image/")) {
            return ResponseEntity.status(415).body("hanya gambar");
        }
        Path folder = Path.of("data/publik").toAbsolutePath();
        Files.createDirectories(folder);
        String nama = UUID.randomUUID() + "." + StringUtils.getFilenameExtension(file.getOriginalFilename());
        file.transferTo(folder.resolve(nama));
        return ResponseEntity.ok("/publik/" + nama);
    }

    @Configuration
    static class Publik implements WebMvcConfigurer {
        @Override
        public void addResourceHandlers(ResourceHandlerRegistry registry) {
            registry.addResourceHandler("/publik/**").addResourceLocations("file:data/publik/");
        }
    }
}
