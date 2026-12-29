package lab.idp.papan.dto;

import java.util.List;

/** Amplop daftar berhalaman (offset). */
public record HalamanResponse(List<PengumumanResponse> data, int page, int size, long totalData, int totalHalaman) {
}
