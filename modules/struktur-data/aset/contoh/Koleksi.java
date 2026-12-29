import java.util.*;

public class Koleksi {
    public static void main(String[] args) {
        List<String> datang = List.of("Rio", "Ani", "Ani", "Dewa", "Rio", "Ani");

        List<String> daftar = new ArrayList<>(datang);
        Set<String> unik = new LinkedHashSet<>(datang);
        Map<String, Integer> berapaKali = new LinkedHashMap<>();
        for (String nama : datang) {
            berapaKali.merge(nama, 1, Integer::sum);
        }

        System.out.println("List : " + daftar);
        System.out.println("Set  : " + unik);
        System.out.println("Map  : " + berapaKali);
    }
}
