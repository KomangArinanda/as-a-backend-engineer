package lab.idp.toko.katalog;

public class KatalogException extends RuntimeException {
    public final int status;

    public KatalogException(int status, String pesan) {
        super(pesan);
        this.status = status;
    }
}
