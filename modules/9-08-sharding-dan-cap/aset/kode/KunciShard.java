package lab.idp.toko;

// Kolom yang menentukan sebuah pesanan disimpan di shard mana.
final class KunciShard {

    static final String NAMA = "pembeli_id";

    static int ambil(int pembeliId, int tokoId) {
        return pembeliId;
    }
}
