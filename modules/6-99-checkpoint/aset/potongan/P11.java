// Semua endpoint /orders/** sudah wajib membawa JWT yang valid.
@GetMapping("/orders/{id}")
public Map<String, Object> satu(@PathVariable long id) {
    return db.sql("SELECT id, pemilik, total, status FROM orders WHERE id = ?")
            .param(id).query().singleRow();
}
