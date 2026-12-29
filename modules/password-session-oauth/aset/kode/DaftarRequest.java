package lab.idp.akun.dto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DaftarRequest(
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72) String password) {

    // BCrypt hanya menerima 72 byte; satu huruf seperti "é" memakai lebih dari satu byte.
    @AssertTrue
    public boolean isPasswordMuat() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    // Record mencetak semua field. Ditimpa agar password tidak pernah ikut tercetak.
    @Override
    public String toString() {
        return "DaftarRequest[email=" + email + ", password=***]";
    }
}
