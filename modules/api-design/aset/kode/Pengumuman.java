package lab.idp.papan.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "pengumuman")
public class Pengumuman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String judul;

    @Column(nullable = false, length = 2000)
    private String isi;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Kategori kategori;

    @Column(name = "dibuat_pada", nullable = false)
    private Instant dibuatPada;

    protected Pengumuman() {
    }

    public Pengumuman(String judul, String isi, Kategori kategori) {
        this.judul = judul;
        this.isi = isi;
        this.kategori = kategori;
        this.dibuatPada = Instant.now();
    }

    public Long getId() { return id; }
    public String getJudul() { return judul; }
    public String getIsi() { return isi; }
    public Kategori getKategori() { return kategori; }
    public Instant getDibuatPada() { return dibuatPada; }
}
