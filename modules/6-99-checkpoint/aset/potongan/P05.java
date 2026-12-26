// Pekerjaan ekspor faktur, dipanggil dari bean lain.
@Bean
ThreadPoolTaskExecutor eksporExecutor() {
    var e = new ThreadPoolTaskExecutor();
    e.setCorePoolSize(4);
    e.setMaxPoolSize(50);
    return e;
}

@Async("eksporExecutor")
public void ekspor(long orderId) {
    faktur.kirim(orderId); // bisa melempar exception
    db.sql("UPDATE orders SET faktur_terkirim = true WHERE id = ?").param(orderId).update();
}
