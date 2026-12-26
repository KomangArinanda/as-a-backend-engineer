package lab.idp.checkout;

import java.util.List;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;

/**
 * Jejak antar proses: id dari MDC dibawa lewat header record, lalu dipasang lagi ke MDC di consumer.
 * Header: "correlation-id" (teks id) dan "traceparent" (format W3C: 00-{traceId 32 hex}-{spanId 16 hex}-01).
 * MDC: kunci "correlationId" dan "traceId".
 */
final class Jejak {
    static final String HEADER_ID = "correlation-id";
    static final String HEADER_TRACE = "traceparent";

    private Jejak() {}

    /** Header untuk record yang akan dikirim. Dipanggil di thread yang memanggil send(), jadi MDC thread itu terbaca. */
    static List<Header> headerKeluar() {
        // TODO(lab): ambil correlationId dari MDC, buat traceparent baru, kembalikan keduanya sebagai header.
        // Kalau MDC kosong (tidak ada request HTTP), kembalikan daftar kosong.
        return List.of();
    }

    /** Pasang MDC dari header record yang baru diterima. Header tidak ada: jangan pasang apa pun. */
    static void pasangMdc(ConsumerRecord<?, ?> record) {
        // TODO(lab): baca header, isi MDC "correlationId" dan "traceId" (ambil 32 hex di tengah traceparent).
    }

    /** Hapus kunci MDC yang kamu pasang. Thread consumer dipakai ulang untuk record berikutnya. */
    static void bersihkanMdc() {
        // TODO(lab)
    }
}
