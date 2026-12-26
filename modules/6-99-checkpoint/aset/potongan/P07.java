// Unggah foto produk. Konfigurasi: spring.servlet.multipart.max-file-size=2GB
@PostMapping("/produk/{id}/foto")
public void foto(@PathVariable long id, @RequestParam MultipartFile file) throws IOException {
    if (!file.getContentType().startsWith("image/")) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
    byte[] isi = file.getBytes();
    Files.write(dir.resolve(UUID.randomUUID().toString()), isi);
}
