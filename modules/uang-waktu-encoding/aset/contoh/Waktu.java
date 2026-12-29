import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Waktu {
    public static void main(String[] args) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        ZoneId wib = ZoneId.of("Asia/Jakarta");
        ZoneId wita = ZoneId.of("Asia/Makassar");
        ZoneId wit = ZoneId.of("Asia/Jayapura");

        Instant saat = Instant.parse("2026-08-16T16:30:00Z");
        System.out.println("tersimpan (UTC) : " + saat);
        System.out.println("WIB             : " + f.format(saat.atZone(wib)));
        System.out.println("WITA            : " + f.format(saat.atZone(wita)));
        System.out.println("WIT             : " + f.format(saat.atZone(wit)));

        LocalDateTime jamDinding = LocalDateTime.parse("2026-08-17T10:00");
        System.out.println("10.00 di WIB    : " + jamDinding.atZone(wib).toInstant());
        System.out.println("10.00 di WIT    : " + jamDinding.atZone(wit).toInstant());

        LocalDate hari = LocalDate.parse("2026-08-17");
        System.out.println("awal 17 Agustus WITA  : " + hari.atStartOfDay(wita).toInstant());
        System.out.println("akhir 17 Agustus WITA : " + hari.plusDays(1).atStartOfDay(wita).toInstant());
    }
}
