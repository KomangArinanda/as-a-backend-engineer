package lab.idp.papan.dto;

import java.util.List;

/** Amplop daftar berbasis cursor. berikutnya bernilai null bila sudah habis. */
public record FeedResponse(List<PengumumanResponse> data, String berikutnya) {
}
