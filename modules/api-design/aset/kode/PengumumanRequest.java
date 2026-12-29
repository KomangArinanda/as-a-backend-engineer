package lab.idp.papan.dto;

import jakarta.validation.constraints.*;
import lab.idp.papan.entity.Kategori;

public record PengumumanRequest(
        @NotBlank @Size(max = 150) String judul,
        @NotBlank @Size(max = 2000) String isi,
        @NotNull Kategori kategori) {
}
