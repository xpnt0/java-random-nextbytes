import java.util.Random;

/** Vulnerable on purpose: security tokens from a shared java.util.Random. */
public class Demo {
    private static final Random RANDOM = new Random();

    static String issue() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return Crack.hex(b);
    }

    public static void main(String[] args) {
        for (int i = 1; i <= 5; i++) System.out.println(i + " " + issue());
    }
}
