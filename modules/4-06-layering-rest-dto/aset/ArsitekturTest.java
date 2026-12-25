package lab.idp.toko;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

// Disediakan modul 4-06. Kamu cukup membaca aturannya; JUnit dibahas di Track 5.
class ArsitekturTest {

    private final JavaClasses kelas = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("lab.idp.toko");

    @Test
    void controllerTidakMemakaiRepository() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..repository..")
                .because("aturan bisnis ada di service")
                .check(kelas);
    }

    @Test
    void controllerTidakMemakaiEntity() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..entity..")
                .because("klien hanya boleh melihat DTO")
                .check(kelas);
    }

    @Test
    void serviceTidakBergantungPadaController() {
        noClasses().that().resideInAPackage("..service..")
                .should().dependOnClassesThat().resideInAPackage("..controller..")
                .because("dependensi hanya mengalir ke bawah")
                .check(kelas);
    }
}
