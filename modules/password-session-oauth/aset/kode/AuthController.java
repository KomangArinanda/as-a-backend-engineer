package lab.idp.akun.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lab.idp.akun.dto.AkunResponse;
import lab.idp.akun.dto.DaftarRequest;
import lab.idp.akun.dto.LoginRequest;
import lab.idp.akun.service.AuthService;
import lab.idp.akun.web.BelumDikerjakanException;
import lab.idp.akun.web.TidakBerhakException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    static final String KUNCI = "akun";

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/api/daftar")
    @ResponseStatus(HttpStatus.CREATED)
    public AkunResponse daftar(@Valid @RequestBody DaftarRequest request) {
        return service.daftar(request);
    }

    @PostMapping("/api/login")
    public AkunResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        AkunResponse akun = service.periksa(request);
        // TODO tahap 3: buang session lama bila ada, buat session baru,
        // lalu simpan akun di dalamnya dengan kunci KUNCI.
        return akun;
    }

    @GetMapping("/api/saya")
    public AkunResponse saya(HttpServletRequest http) {
        // TODO tahap 3: ambil session TANPA membuat yang baru. Bila tidak ada session
        // atau tidak berisi akun, lempar TidakBerhakException("Silakan login").
        throw new BelumDikerjakanException("tahap 3: saya");
    }

    @PostMapping("/api/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest http) {
        // TODO tahap 4: akhiri session di SERVER bila ada.
        throw new BelumDikerjakanException("tahap 4: logout");
    }
}
