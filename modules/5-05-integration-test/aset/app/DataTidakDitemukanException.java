package lab.idp.toko;

public class DataTidakDitemukanException extends RuntimeException {

    public DataTidakDitemukanException(String jenis, Long id) {
        super(jenis + " " + id + " tidak ditemukan");
    }
}
