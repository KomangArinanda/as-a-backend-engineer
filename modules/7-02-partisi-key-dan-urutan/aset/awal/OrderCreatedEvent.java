package lab.idp.checkout;

/** Event checkout. Serialisasi yang benar dibahas di 7-03, di sini cukup JSON tulisan tangan. */
public record OrderCreatedEvent(String eventId, String orderId, String customerId, long totalAmount) {
    public String toJson() {
        return String.format("{\"eventId\":\"%s\",\"orderId\":\"%s\",\"customerId\":\"%s\",\"totalAmount\":%d}",
                eventId, orderId, customerId, totalAmount);
    }
}
