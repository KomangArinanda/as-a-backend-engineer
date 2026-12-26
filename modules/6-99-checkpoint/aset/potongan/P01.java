// Endpoint unggah bukti bayar.
@PostMapping("/orders/{id}/bukti")
public ResponseEntity<?> bukti(@PathVariable long id, @RequestParam("file") MultipartFile file)
        throws IOException {
    Files.createDirectories(uploadDir);
    Path tujuan = uploadDir.resolve(file.getOriginalFilename());
    try (var in = file.getInputStream()) {
        Files.copy(in, tujuan);
    }
    return ResponseEntity.status(201).body(Map.of("berkas", tujuan.getFileName().toString()));
}
