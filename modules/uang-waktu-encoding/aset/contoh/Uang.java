import java.math.BigDecimal;
import java.math.RoundingMode;

public class Uang {
    public static void main(String[] args) {
        double saldo = 0;
        for (int i = 0; i < 100; i++) {
            saldo = saldo + 0.10;
        }
        System.out.println("double 100 x 0.10   : " + saldo);
        System.out.println("sama dengan 10.0?   : " + (saldo == 10.0));
        System.out.println("(long) (0.29 * 100) : " + (long) (0.29 * 100));

        BigDecimal tepat = BigDecimal.ZERO;
        for (int i = 0; i < 100; i++) {
            tepat = tepat.add(new BigDecimal("0.10"));
        }
        System.out.println("BigDecimal          : " + tepat);

        System.out.println("new BigDecimal(0.1) : " + new BigDecimal(0.1));
        BigDecimal a = new BigDecimal("2.0");
        BigDecimal b = new BigDecimal("2.00");
        System.out.println("equals              : " + a.equals(b));
        System.out.println("compareTo == 0      : " + (a.compareTo(b) == 0));

        for (String teks : new String[] {"2.5", "3.5", "2.4", "-2.5"}) {
            BigDecimal x = new BigDecimal(teks);
            System.out.println(teks + " HALF_UP=" + x.setScale(0, RoundingMode.HALF_UP)
                    + " HALF_EVEN=" + x.setScale(0, RoundingMode.HALF_EVEN)
                    + " DOWN=" + x.setScale(0, RoundingMode.DOWN));
        }

        try {
            BigDecimal.ONE.divide(new BigDecimal("3"));
        } catch (ArithmeticException e) {
            System.out.println("1 / 3 tanpa aturan  : ArithmeticException");
        }
        System.out.println("1 / 3 dengan aturan : "
                + BigDecimal.ONE.divide(new BigDecimal("3"), 2, RoundingMode.HALF_UP));
    }
}
