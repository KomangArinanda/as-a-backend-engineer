package lab.idp.akun.service;

import lab.idp.akun.dto.AkunResponse;
import lab.idp.akun.dto.DaftarRequest;
import lab.idp.akun.dto.LoginRequest;
import lab.idp.akun.entity.Akun;
import lab.idp.akun.repository.AkunRepository;
import lab.idp.akun.web.BelumDikerjakanException;
import lab.idp.akun.web.KonflikException;
import lab.idp.akun.web.TidakBerhakException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AkunRepository repository;
    private final PasswordEncoder encoder;
    // Hash dari teks yang bukan password siapa pun. Dipakai di tahap 2.
    private final String hashPalsu;

    public AuthService(AkunRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
        this.hashPalsu = encoder.encode("bukan-password-siapa-pun");
    }

    public AkunResponse daftar(DaftarRequest request) {
        // TODO tahap 1: tolak email yang sudah ada (KonflikException),
        // lalu simpan akun dengan HASIL HASH, bukan password asli.
        throw new BelumDikerjakanException("tahap 1: daftar");
    }

    public AkunResponse periksa(LoginRequest request) {
        // TODO tahap 2: cari akun menurut email, cocokkan password dengan hash.
        // Email tidak dikenal dan password salah harus dijawab sama persis:
        // TidakBerhakException("Email atau password salah").
        throw new BelumDikerjakanException("tahap 2: login");
    }
}
