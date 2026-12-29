package lab.idp.pinjam.web;

public class TidakDitemukanException extends RuntimeException {
    public TidakDitemukanException(String pesan) {
        super(pesan);
    }
}
