package lab.idp.checkout;

/** Kegagalan permanen: data atau aturan bisnis salah, mengulang tidak akan membantu (K2). */
class DataTidakValidException extends RuntimeException {
    DataTidakValidException(String pesan) {
        super(pesan);
    }
}
