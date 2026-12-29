package lab.idp.akun.web;

public class KonflikException extends RuntimeException {
    public KonflikException(String pesan) {
        super(pesan);
    }
}
