"""Menambahkan satu pustaka versi lama ke pom.xml proyek lab (bahan latihan pemindaian)."""
from pathlib import Path

pom = Path("pom.xml")
teks = pom.read_text()
blok = """
\t\t<!-- ISI 8: pustaka ini tidak dipakai kode mana pun. -->
\t\t<dependency>
\t\t\t<groupId>org.apache.commons</groupId>
\t\t\t<artifactId>commons-text</artifactId>
\t\t\t<version>1.9</version>
\t\t</dependency>
"""
if "commons-text" not in teks:
    pom.write_text(teks.replace("<dependencies>", "<dependencies>" + blok, 1))
print("pom.xml siap")
