// OrderService. Pool koneksi kecil; gateway milik pihak lain.
private final RestClient http = RestClient.create(gatewayUrl);

@Transactional
public String bayar(long id) {
    var order = cari(id);
    http.post().uri("/charge?orderId={id}", id)
            .header("Idempotency-Key", "order-" + id)
            .retrieve().toBodilessEntity();
    db.sql("UPDATE orders SET status = 'LUNAS' WHERE id = ?").param(id).update();
    return "LUNAS";
}
