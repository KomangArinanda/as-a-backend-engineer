package lab.idp.pinjam.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "peminjaman")
public class Peminjaman {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buku_id")
    private Buku buku;

    private String peminjam;

    @Column(name = "dipinjam_pada")
    private OffsetDateTime dipinjamPada;

    @Column(name = "dikembalikan_pada")
    private OffsetDateTime dikembalikanPada;

    protected Peminjaman() { }

    public Peminjaman(Buku buku, String peminjam) {
        this.buku = buku;
        this.peminjam = peminjam;
        this.dipinjamPada = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public Buku getBuku() { return buku; }
    public String getPeminjam() { return peminjam; }
    public OffsetDateTime getDipinjamPada() { return dipinjamPada; }
    public OffsetDateTime getDikembalikanPada() { return dikembalikanPada; }

    public void tandaiKembali() { this.dikembalikanPada = OffsetDateTime.now(); }
}
