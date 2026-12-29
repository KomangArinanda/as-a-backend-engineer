package lab.idp.katalog;

import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Satu dokumen di koleksi "produk". Isi atribut berbeda menurut kategori. */
@Document("produk")
public record Produk(@Id Integer id, String nama, String kategori, String merek,
                     long harga, int stok, boolean aktif, Map<String, Object> atribut) {}
