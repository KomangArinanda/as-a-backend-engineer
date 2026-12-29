import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Jadwal {
    record Acara(String nama, Instant mulai) {}

    static final DateTimeFormatter F = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    public static void main(String[] args) throws IOException {
        List<Acara> daftar = new ArrayList<>();
        for (String baris : Files.readAllLines(Path.of("jadwal.csv"), StandardCharsets.UTF_8)) {
            String[] k = baris.split(";");
            daftar.add(new Acara(k[0], keInstant(LocalDateTime.parse(k[1]), ZoneId.of(k[2]))));
        }
        for (Acara a : daftar) {
            System.out.println(a.nama() + " | UTC " + a.mulai()
                    + " | WIB " + tampil(a.mulai(), ZoneId.of("Asia/Jakarta"))
                    + " | WITA " + tampil(a.mulai(), ZoneId.of("Asia/Makassar"))
                    + " | WIT " + tampil(a.mulai(), ZoneId.of("Asia/Jayapura")));
        }
        LocalDate hari = LocalDate.parse("2026-08-17");
        for (String zona : new String[] {"Asia/Jakarta", "Asia/Jayapura"}) {
            System.out.println("Acara tanggal " + hari + " menurut " + zona + " : "
                    + daftar.stream().filter(a -> pada(a.mulai(), hari, ZoneId.of(zona))).count());
        }
    }

    // TODO 1: ubah jam dinding di suatu zona menjadi Instant.
    static Instant keInstant(LocalDateTime jamDinding, ZoneId zona) {
        return Instant.EPOCH;
    }

    // TODO 2: tampilkan Instant sebagai jam dinding di zona itu, dengan format F.
    static String tampil(Instant saat, ZoneId zona) {
        return "?";
    }

    // TODO 3: true bila saat berada pada [00:00 hari itu, 00:00 hari berikutnya) menurut zona.
    static boolean pada(Instant saat, LocalDate hari, ZoneId zona) {
        return false;
    }
}
