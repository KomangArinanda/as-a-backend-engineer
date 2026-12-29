import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public class Teks {
    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        for (String s : new String[] {"A", "é", "€", "☕", "😀"}) {
            byte[] isi = s.getBytes(StandardCharsets.UTF_8);
            out.println(s + "  length=" + s.length()
                    + "  codePoint=" + s.codePointCount(0, s.length())
                    + "  byte=" + isi.length
                    + "  hex=" + HexFormat.ofDelimiter(" ").formatHex(isi));
        }

        byte[] kiriman = "Café ☕".getBytes(StandardCharsets.UTF_8);
        out.println("dibaca UTF-8      : " + new String(kiriman, StandardCharsets.UTF_8));
        out.println("dibaca ISO-8859-1 : " + new String(kiriman, StandardCharsets.ISO_8859_1));
        out.println("ditulis ASCII     : "
                + new String("Café".getBytes(StandardCharsets.US_ASCII), StandardCharsets.US_ASCII));
    }
}
