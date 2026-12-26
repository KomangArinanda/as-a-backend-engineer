// OrderService: membuat order lalu memberi tahu pelanggan "di belakang layar".
public long buat(String pemilik, OrderBaru baru) {
    long id = simpan(pemilik, baru);
    kirimEmail(id);
    return id;
}

@Async
public void kirimEmail(long id) {
    server.kirim(id); // kurang lebih 1,5 detik
}
