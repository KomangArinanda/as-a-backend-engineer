public class Inisial {
    public static void main(String[] args) {
        String[] nama = {"Ayu Lestari", "Budi Santoso", "Sukarno", "Citra Dewi"};
        cetakSemua(nama);
    }

    static void cetakSemua(String[] nama) {
        for (int i = 0; i < nama.length; i++) {
            System.out.println(inisial(nama[i]));
        }
    }

    static String inisial(String lengkap) {
        int spasi = lengkap.indexOf(' ');
        String depan = lengkap.substring(0, 1);
        String belakang = lengkap.substring(spasi + 1, spasi + 2);
        String awal = lengkap.substring(0, spasi);
        return depan + belakang + " (" + awal + ")";
    }
}
