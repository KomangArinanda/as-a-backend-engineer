package lab.idp.akun.dto;

import java.io.Serializable;

// Disimpan juga di dalam session, sehingga ditandai Serializable.
public record AkunResponse(Long id, String email) implements Serializable {
}
