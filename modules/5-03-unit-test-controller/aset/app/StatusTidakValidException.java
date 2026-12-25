package lab.idp.toko;

public class StatusTidakValidException extends RuntimeException {
    public StatusTidakValidException(StatusOrder dari, StatusOrder ke) {
        super("transisi " + dari + " ke " + ke + " tidak diizinkan");
    }
}
