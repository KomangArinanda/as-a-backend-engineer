package lab.idp.katalog;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Satu dokumen di koleksi "ulasan". produk_id menunjuk ke _id produk (reference). */
@Document("ulasan")
public record Ulasan(@Id String id, @Field("produk_id") Integer produkId, int rating, String isi,
                     Instant waktu) {}
