package lab.idp.pinjam.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "buku")
public class Buku {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String judul;
    private String penulis;
    private Integer stok;

    public Long getId() { return id; }
    public String getJudul() { return judul; }
    public String getPenulis() { return penulis; }
    public Integer getStok() { return stok; }

    public void setJudul(String judul) { this.judul = judul; }
    public void setPenulis(String penulis) { this.penulis = penulis; }
    public void setStok(Integer stok) { this.stok = stok; }
}
