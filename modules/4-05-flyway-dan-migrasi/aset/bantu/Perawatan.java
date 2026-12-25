package lab.idp.toko;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Berkas bantu, hanya untuk lab: --perawatan=info, repair, atau clean menjalankan perintah
 * Flyway itu sebagai ganti migrate saat start.
 */
@Configuration
@ConditionalOnProperty("perawatan")
class Perawatan {

    @Bean
    FlywayMigrationStrategy strategi(@Value("${perawatan}") String aksi) {
        return (Flyway flyway) -> {
            switch (aksi) {
                case "info" -> {
                    for (MigrationInfo m : flyway.info().all()) {
                        String versi = m.getVersion() == null ? "R" : m.getVersion().getVersion();
                        System.out.println(">> " + versi + " | " + m.getDescription()
                                + " | " + m.getState().getDisplayName());
                    }
                }
                case "repair" -> {
                    var hasil = flyway.repair();
                    System.out.println(">> repair: " + hasil.repairActions);
                }
                case "clean" -> {
                    flyway.clean();
                    System.out.println(">> clean selesai");
                }
                default -> throw new IllegalArgumentException("perawatan tidak dikenal: " + aksi);
            }
        };
    }
}
