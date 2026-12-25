import java.util.Random;

/** Recovers java.util.Random state from one nextBytes() output and predicts its neighbours. */
public class Crack {
    static final long A = 0x5DEECE66DL, C = 0xBL, MASK = (1L << 48) - 1;
    static final long A_INV = 0xDFE05BCB1365L; // A * A_INV = 1 mod 2^48

    static long next(long s) { return (s * A + C) & MASK; }
    static long prev(long s) { return ((s - C) * A_INV) & MASK; }

    /** nextBytes() writes each nextInt() least significant byte first. */
    static int intAt(byte[] b, int i) {
        return (b[i] & 0xff) | (b[i + 1] & 0xff) << 8 | (b[i + 2] & 0xff) << 16 | (b[i + 3] & 0xff) << 24;
    }

    /** State right after the first int of the token, or -1. An int is the top 32 of 48 bits, so 16 are unknown. */
    static long recover(byte[] token) {
        long high = (intAt(token, 0) & 0xffffffffL) << 16;
        for (int low = 0; low < 1 << 16; low++) {
            long s = high | low, t = s;
            boolean ok = true;
            for (int i = 4; ok && i + 4 <= token.length; i += 4) {
                t = next(t);
                ok = (int) (t >>> 16) == intAt(token, i);
            }
            if (ok) return s;
        }
        return -1;
    }

    /** Token produced by a generator whose current state is s. */
    static byte[] tokenFrom(long s, int len) {
        byte[] b = new byte[len];
        new Random(s ^ A).nextBytes(b); // the constructor XORs the seed with A, so undo it
        return b;
    }

    static byte[] unhex(String h) {
        byte[] b = new byte[h.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /** The token must be hex. Convert any other encoding, such as Base64, first. */
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2 || !args[0].matches("([0-9a-fA-F]{8}){2,}")
                || args.length == 2 && !args[1].matches("[0-9]{1,4}")) {
            System.err.println("usage: java Crack <hex token, 8+ bytes, multiple of 4> [count, 0-9999]");
            System.exit(2);
        }
        byte[] token = unhex(args[0]);
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        int ints = token.length / 4;

        long s = recover(token);
        if (s < 0) {
            System.err.println("no state found: not a java.util.Random nextBytes() output");
            System.exit(1);
        }

        long start = prev(s); // state just before the token was generated
        for (int i = 0; i < count * ints; i++) start = prev(start);
        for (int n = -count; n <= count; n++) {
            System.out.printf("%+d %s%s%n", n, hex(tokenFrom(start, token.length)), n == 0 ? "  <- input" : "");
            for (int i = 0; i < ints; i++) start = next(start);
        }
    }
}
