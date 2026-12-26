package lab.idp.checkout;

/** Isi (payload) event versi 1. Identitas event ada di amplop (EventEnvelope), bukan di sini. */
public record OrderCreatedEvent(String orderId, String customerId, long totalAmount) {}
