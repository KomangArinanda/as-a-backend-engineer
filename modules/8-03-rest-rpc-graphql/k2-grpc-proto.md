# K2. RPC dengan gRPC dan kontrak proto [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** RPC membuat panggilan jaringan berbentuk pemanggilan method. gRPC menuliskan kontraknya di berkas `.proto`, menghasilkan kode server dan klien, dan mengirim pesan biner lewat HTTP/2.
- **Mekanisme:** Tiap field punya nama, tipe, dan nomor. Di kabel hanya nomor dan nilai yang dikirim, bukan nama. Hasil panggilan ada di `grpc-status` pada trailer; status HTTP tetap `200` walaupun method gagal.
- **Analogi:** Seperti formulir bernomor kolom yang dicetak sama untuk pengirim dan penerima: cukup menulis "kolom 2: DIBAYAR".
- **Salah kaprah umum:** (1) "RPC sama dengan memanggil method lokal." Jaringan bisa lambat atau putus, jadi perlu deadline. (2) "Klien tidak perlu `.proto`." Tanpa kontrak, byte-nya tidak punya nama dan arti.
- **Pendalaman:** [S] Server, client, dan bidirectional streaming. [B] Interceptor, reflection, health service.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan harga memakai `int64 diskon = 3;`. Klien harus membedakan "diskon nol" dari "diskon tidak dikirim server". Mengapa kontrak itu tidak cukup, dan bagaimana mengubahnya?
- **Pertanyaan varian:** Mengapa halaman web di browser biasa tidak bisa memanggil server gRPC ini secara langsung?
- **Kriteria tuntas:** Field skalar proto3 tanpa penanda memakai nilai default, sehingga nol dan tidak dikirim terlihat sama; gunakan `optional` (tersedia `hasDiskon()`) atau tipe pembungkus, dengan nomor yang sama. Varian: API browser tidak memberi kendali atas frame HTTP/2 dan trailer yang dipakai gRPC, sehingga perlu gRPC-Web atau gateway.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Data layar yang sama dalam satu pesan gRPC: kira-kira berapa byte dibanding 3501 byte REST? Apa isi byte-nya?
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
