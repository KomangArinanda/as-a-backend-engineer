package lab.idp.toko;

import java.time.LocalDate;

public class Kupon {

    private final LocalDate kedaluwarsa;

    public Kupon(LocalDate kedaluwarsa) {
        this.kedaluwarsa = kedaluwarsa;
    }

    /** Berlaku sampai dan termasuk tanggal kedaluwarsa. */
    public boolean masihBerlaku() {
        return !LocalDate.now().isAfter(kedaluwarsa);
    }
}
