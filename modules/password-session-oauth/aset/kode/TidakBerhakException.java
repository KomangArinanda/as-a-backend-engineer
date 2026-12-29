package lab.idp.akun.web;

public class TidakBerhakException extends RuntimeException {
    public TidakBerhakException(String pesan) {
        super(pesan);
    }
}
