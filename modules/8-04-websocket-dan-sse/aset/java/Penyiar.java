package lab.idp.toko;

import java.util.function.Consumer;

/** Menyebarkan pesan ke semua pihak yang mendengarkan suatu saluran. */
public interface Penyiar {
    void siarkan(String saluran, String pesan);

    void dengarkan(String saluran, Consumer<String> penerima);
}
