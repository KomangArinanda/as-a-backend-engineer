# K3. GraphQL: schema dan resolver [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Schema mendaftar tipe dan field yang boleh diminta. Klien menulis query berisi field yang ia perlukan, dan resolver di server mengambil nilai untuk field itu.
- **Mekanisme:** Server memvalidasi query terhadap schema, lalu menjalankan resolver dari akar ke daun. Field tanpa resolver khusus dibaca dari property objek. Tanda `!` berarti tidak boleh `null`; pelanggaran membuat `null` merambat ke induk. Kegagalan dilaporkan di `errors`, sering dengan status HTTP `200`.
- **Analogi:** Seperti memesan dari menu: hanya yang tertulis di menu yang bisa dipesan, dan Anda memilih sendiri isinya.
- **Salah kaprah umum:** (1) "GraphQL mengambil data langsung dari database." Resolver adalah kode Anda. (2) "Status `200` berarti berhasil." Periksa `errors`.
- **Pendalaman:** [S] Mutation, variables, fragment. [B] Subscription dan federation.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Field `telepon` hanya boleh dilihat oleh pemilik akun. Di mana pemeriksaan hak akses ditaruh pada API GraphQL, dan mengapa mengamankan URL `/graphql` saja tidak cukup?
- **Pertanyaan varian:** Bagaimana Anda menghapus sebuah field dari schema tanpa merusak klien lama?
- **Kriteria tuntas:** Semua query memakai satu URL, dan objek yang sama bisa dicapai lewat beberapa jalur; periksa di resolver atau service berdasarkan identitas dan objek yang diminta, dengan autentikasi di URL sebagai lapisan awal. Varian: tandai `@deprecated`, ukur pemakaian per field, beri tahu pemakai, hapus sesudah pemakaian habis.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila query meminta field yang tidak ada di schema, misalnya `catatanInternal`?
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
