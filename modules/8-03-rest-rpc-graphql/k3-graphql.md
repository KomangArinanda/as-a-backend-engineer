# K3. GraphQL: schema dan resolver [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Kirim bertahap: schema dan query, lalu resolver (beserta database dan SQL), lalu `!` dan `errors`.
- **Inti:** Schema mendaftar apa yang boleh diminta. Query dari klien menyebut field yang ia mau. Resolver adalah fungsi di server yang mengambil nilainya.
- **Mekanisme:** (1) Server memeriksa query terhadap schema. (2) Resolver dijalankan dari pertanyaan pertama menuju bagian dalam, hanya untuk field yang diminta. (3) `!` berarti tidak boleh kosong (`null`); bila dilanggar, pembungkusnya ikut dikosongkan sampai tempat yang boleh kosong. (4) Kegagalan ditulis di `errors`, sering dengan status HTTP `200`.
- **Analogi:** Daftar menu: yang tidak tertulis tidak bisa dipesan. Batasnya: di GraphQL Anda juga memilih bagian mana dari hidangan yang dikirim.
- **Salah kaprah umum:** (1) "GraphQL mengambil data sendiri dari database." Resolver adalah kode Anda. (2) "Status `200` berarti lengkap." Periksa `errors`.
- **Pendalaman:** [S] Mutation (mengubah data) dan variables. [B] Subscription dan federation.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Schema: `type Query { buku: Buku }`, `type Buku { judul: String!  penulis: Penulis }`, `type Penulis { nama: String! }`. Query: `{ buku { judul penulis { nama } } }`. Ternyata nama penulisnya tidak ada di database. Apa isi `data`, dan apa yang juga muncul?
- **Pertanyaan varian:** Dengan schema lab, tulis query yang hanya meminta total tiap pesanan pelanggan 2 beserta nama produk tiap itemnya.
- **Kriteria tuntas:** `judul` tetap terisi, `penulis` menjadi `null` (tempat pertama yang boleh kosong), dan ada `errors` yang menunjuk `buku/penulis/nama`. Varian: `{ pesananPelanggan(pelangganId: 2) { total item { produk { nama } } } }`.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila query meminta field yang tidak ada di schema, misalnya `catatanInternal`?
- **Sebelum perintah:** blok pertama menulis schema, blok kedua menulis resolver. `@Controller` menandai kelas berisi resolver; `@Argument` mengambil masukan dari query; `List<X>` berarti daftar berisi X. Sesudah `mulai`, `gql '...'` mengirim query, dan `head -c 300` hanya menampilkan 300 karakter pertama.
- **Perintah:**
  ```
  cd ~/labs/track8/8-03
  cat > src/main/resources/graphql/pesanan.graphqls <<'EOF'
  type Query {
    pesananPelanggan(pelangganId: ID!): [Pesanan!]!
  }
  type Pesanan {
    id: ID!
    status: String!
    total: Int!
    dibuat: String!
    pelanggan: Pelanggan!
    item: [Item!]!
  }
  type Item {
    qty: Int!
    harga: Int!
    produk: Produk!
  }
  type Pelanggan {
    id: ID!
    nama: String!
    email: String!
    telepon: String
    kota: String!
  }
  type Produk {
    id: ID!
    nama: String!
    harga: Int!
    deskripsi: String!
  }
  EOF
  cat > src/main/java/lab/idp/pesanan/PesananGraphql.java <<'EOF'
  package lab.idp.pesanan;

  import java.util.List;
  import org.springframework.graphql.data.method.annotation.Argument;
  import org.springframework.graphql.data.method.annotation.QueryMapping;
  import org.springframework.graphql.data.method.annotation.SchemaMapping;
  import org.springframework.stereotype.Controller;

  @Controller
  public class PesananGraphql {

      private final Data data;

      public PesananGraphql(Data data) {
          this.data = data;
      }

      @QueryMapping
      public List<Data.Pesanan> pesananPelanggan(@Argument long pelangganId) {
          return data.pesananPelanggan(pelangganId);
      }

      @SchemaMapping
      public Data.Pelanggan pelanggan(Data.Pesanan pesanan) {
          return data.pelanggan(pesanan.pelangganId());
      }

      @SchemaMapping
      public List<Data.Item> item(Data.Pesanan pesanan) {
          return data.item(pesanan.id());
      }

      @SchemaMapping
      public Data.Produk produk(Data.Item item) {
          return data.produk(item.produkId());
      }
  }
  EOF
  mulai
  gql "$LAYAR" | head -c 300; echo
  gql '{ pesananPelanggan(pelangganId: 2) { id pelanggan { nama telepon } } }'
  gql '{ pesananPelanggan(pelangganId: 1) { pelanggan { catatanInternal } } }'
  curl -s -o /dev/null -w '%{http_code}\n' -H 'content-type: application/json' -d '{"query":"{ salah }"}' $B/graphql
  ```
- **Hasil diharapkan:** JSON `data.pesananPelanggan` berbentuk persis seperti query; pelanggan 2 memberi `"telepon":null`; `catatanInternal` ditolak dengan `FieldUndefined` (`ValidationError`); perintah terakhir menulis `200`.
- **Gerbang 2:** Minta mentee menyebut resolver mana yang dipakai untuk `status`, `item`, dan `produk.nama`.
