package lab.idp.katalog;

import java.util.List;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

@Service
public class KatalogService {
  private final MongoTemplate mongo;

  public KatalogService(MongoTemplate mongo) {
    this.mongo = mongo;
  }

  public DetailProduk detail(int id) {
    throw new UnsupportedOperationException("TUGAS: detail");
  }

  public List<Produk> cari(String kategori, long maksHarga) {
    throw new UnsupportedOperationException("TUGAS: cari");
  }

  public Ulasan tambahUlasan(int id, UlasanBaru baru) {
    throw new UnsupportedOperationException("TUGAS: tambahUlasan");
  }

  public List<RingkasanKategori> ringkasan() {
    throw new UnsupportedOperationException("TUGAS: ringkasan");
  }
}
