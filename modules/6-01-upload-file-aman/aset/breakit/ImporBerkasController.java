package lab.idp.berkas.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class ImporBerkasController {

    @PostMapping("/api/v1/impor-berkas")
    String impor(@RequestParam("file") MultipartFile file) throws IOException {
        Path folder = Path.of("data/upload").toAbsolutePath();
        Files.createDirectories(folder);
        file.transferTo(folder.resolve(file.getOriginalFilename()));
        return "tersimpan";
    }
}
