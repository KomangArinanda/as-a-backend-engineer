# K2. RPC dengan gRPC dan kontrak proto [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Kirim bertahap: fungsi jarak jauh, lalu berkas `.proto`, lalu byte dan hasil, lalu deadline.
- **Inti:** RPC berarti memanggil fungsi yang berjalan di program lain. gRPC menuliskan kesepakatannya di berkas `.proto`, lalu kode server dan klien dibuat otomatis darinya.
- **Mekanisme:** (1) Tiap field punya tipe, nama, dan nomor. (2) Yang dikirim lewat jaringan hanya nomor dan nilai dalam bentuk byte. (3) Hasil panggilan ada di `grpc-status`; status HTTP tetap `200` walaupun fungsinya gagal. (4) Karena lewat jaringan, klien memberi batas waktu (deadline).
- **Analogi:** Formulir berkolom nomor yang dipegang pengirim dan penerima. Batasnya: program tidak bisa menebak isi kolom yang tidak ada di formulirnya.
- **Salah kaprah umum:** (1) "RPC sama dengan memanggil fungsi biasa." Jaringan bisa lambat atau putus. (2) "Angka `= 1` adalah nilai awal." Itu nomor field.
- **Pendalaman:** [S] Streaming (banyak pesan dalam satu panggilan). [B] Interceptor, reflection, health service.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kontrak lama menulis `string judul = 1;`. Server mengganti namanya menjadi `string nama_buku = 1;`, nomor dan tipenya tetap. Klien lama belum diperbarui. Apakah klien lama masih menerima judulnya? Jelaskan dengan apa yang dikirim lewat jaringan.
- **Pertanyaan varian:** Sebuah panggilan dijawab status HTTP `200` dengan `grpc-status: 5`. Apa yang terjadi, dan di mana Anda melihatnya?
- **Kriteria tuntas:** Ya, karena yang dikirim nomor field dan nilai, bukan nama; klien lama tetap membaca nomor 1 sebagai `judul`. Varian: pengirimannya berhasil tetapi fungsinya gagal karena yang dicari tidak ada (`NOT_FOUND`); terlihat di trailer.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Data layar yang sama dalam satu pesan gRPC: kira-kira berapa byte dibanding 3501 byte REST? Apa isi byte-nya?
- **Sebelum perintah:** `cat > berkas <<'EOF' ... EOF` berarti "tulis semua baris sampai `EOF` ke berkas itu". Langkahnya: tulis kontrak, tulis isi fungsi di server, jalankan.
- **Membaca kode server** (jelaskan sebelum disalin; tidak perlu dihafal): `package` dan `import` = nama kelompok berkas dan daftar kode lain yang dipakai. `class ... extends ...ImplBase` = kita mengisi kerangka hasil generate. `data.ringkas(...)` mengambil satu baris per barang pesanan. Perulangan `for` mengelompokkan baris itu per pesanan (`Map` = pasangan kunci dan nilai). `newBuilder().set...()` mengisi message sedikit demi sedikit, `build()` menyelesaikannya. `onNext` mengirim jawaban, `onCompleted` menandai selesai.
- **Membaca keluaran:** `-D -` menampilkan header dan trailer; `od -An -tx1 -N 32` menampilkan 32 byte pertama dalam heksadesimal. Lima byte pertama adalah pembungkus milik gRPC, bukan bagian message.
- **Perintah:**
  ```
  cd ~/labs/track8/8-03
  cat > src/main/proto/pesanan.proto <<'EOF'
  syntax = "proto3";

  package lab.idp.pesanan;

  option java_multiple_files = true;
  option java_package = "lab.idp.pesanan.rpc";

  service PesananService {
    rpc DaftarPesanan(DaftarPesananRequest) returns (DaftarPesananReply);
  }
  message DaftarPesananRequest {
    int64 pelanggan_id = 1;
  }
  message DaftarPesananReply {
    string nama_pelanggan = 1;
    repeated Pesanan pesanan = 2;
  }
  message Pesanan {
    int64 id = 1;
    string status = 2;
    repeated Item item = 3;
    int64 total = 4;
  }
  message Item {
    string nama_produk = 1;
    int32 qty = 2;
  }
  EOF
  cat > src/main/java/lab/idp/pesanan/PesananRpc.java <<'EOF'
  package lab.idp.pesanan;

  import io.grpc.stub.StreamObserver;
  import java.util.LinkedHashMap;
  import java.util.Map;
  import lab.idp.pesanan.rpc.DaftarPesananReply;
  import lab.idp.pesanan.rpc.DaftarPesananRequest;
  import lab.idp.pesanan.rpc.Item;
  import lab.idp.pesanan.rpc.Pesanan;
  import lab.idp.pesanan.rpc.PesananServiceGrpc;
  import org.springframework.grpc.server.service.GrpcService;

  @GrpcService
  public class PesananRpc extends PesananServiceGrpc.PesananServiceImplBase {

      private final Data data;

      public PesananRpc(Data data) {
          this.data = data;
      }

      @Override
      public void daftarPesanan(DaftarPesananRequest request, StreamObserver<DaftarPesananReply> out) {
          var reply = DaftarPesananReply.newBuilder();
          Map<Long, Pesanan.Builder> pesanan = new LinkedHashMap<>();
          for (var b : data.ringkas(request.getPelangganId())) {
              reply.setNamaPelanggan(b.namaPelanggan());
              pesanan.computeIfAbsent(b.pesananId(), id -> Pesanan.newBuilder()
                              .setId(id).setStatus(b.status()).setTotal(b.total()))
                      .addItem(Item.newBuilder().setNamaProduk(b.namaProduk()).setQty(b.qty()));
          }
          pesanan.values().forEach(p -> reply.addPesanan(p));
          out.onNext(reply.build());
          out.onCompleted();
      }
  }
  EOF
  cp $A/java/KlienGrpc.java src/main/java/lab/idp/pesanan/
  mulai && ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
  rpc -D - -o rpc.bin -w 'byte=%{size_download}\n'
  od -An -tx1 -N 32 rpc.bin
  klien target/classes
  ```
- **Hasil diharapkan:** `HTTP/2 200`, `content-type: application/grpc`, `grpc-status: 0`, `byte=337`; byte diawali `00 00 00 01 4c` (penanda tanpa kompresi dan panjang pesan) lalu `0a 0a 53 61 72 69` (field 1, panjang 10, "Sari..."); klien menulis `pelanggan=Sari Utami pesanan=5` dan `pertama id=101 status=DIBAYAR total=90000 item=3`.
- **Gerbang 2:** Minta mentee menunjukkan di mana nama `nama_pelanggan` berada dalam byte, lalu menjelaskan dari mana klien mengetahuinya.
