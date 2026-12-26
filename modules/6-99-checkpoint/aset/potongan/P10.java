// application.properties
// management.endpoint.health.probes.enabled=true
// management.endpoint.health.group.liveness.include=livenessState,db
// (orkestrator me-restart instance yang liveness-nya gagal)

// Metrik order
meterRegistry.counter("order.dibuat", "orderId", String.valueOf(id), "email", email).increment();
