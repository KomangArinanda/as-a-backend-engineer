package lab.idp.pesanan;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import lab.idp.pesanan.rpc.DaftarPesananReply;
import lab.idp.pesanan.rpc.DaftarPesananRequest;
import lab.idp.pesanan.rpc.PesananServiceGrpc;

/** Klien gRPC kecil yang memakai stub hasil generate. Disalin pada konsep gRPC. */
public class KlienGrpc {
    public static void main(String[] args) {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("127.0.0.1", 58831).usePlaintext().build();
        try {
            var stub = PesananServiceGrpc.newBlockingStub(channel);
            DaftarPesananReply reply = stub.daftarPesanan(
                    DaftarPesananRequest.newBuilder().setPelangganId(1).build());
            System.out.println("pelanggan=" + reply.getNamaPelanggan() + " pesanan=" + reply.getPesananCount());
            var p = reply.getPesanan(0);
            System.out.println("pertama id=" + p.getId() + " status=" + p.getStatus()
                    + " total=" + p.getTotal() + " item=" + p.getItemCount());
        } finally {
            channel.shutdownNow();
        }
    }
}
