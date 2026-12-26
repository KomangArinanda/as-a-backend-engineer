// Klien refund: "gateway kadang lambat, jadi kita coba tiga kali".
public void refund(long orderId, long jumlah) {
    for (int i = 1; i <= 3; i++) {
        try {
            http.post().uri("/refund").body(new Refund(orderId, jumlah)).retrieve().toBodilessEntity();
            return;
        } catch (RestClientException e) {
            log.warn("refund gagal, percobaan {}", i);
        }
    }
    throw new IllegalStateException("refund gagal");
}
