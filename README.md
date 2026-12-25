# java-random-nextbytes

`java.util.Random` is predictable: 8 bytes of `nextBytes()` output are enough to recover its state and compute everything it generated before and after.

Never use it for anything that must be secret or unpredictable, such as tokens, session ids or keys. This demo uses a password reset style token as the example.

## Vulnerable

```java
private static final Random RANDOM = new Random();

byte[] b = new byte[16];
RANDOM.nextBytes(b);
String token = hex(b);
```

## Proof

`Demo` issues five tokens this way. `Crack` gets only the third one and prints its neighbours.

```
$ javac *.java
$ java Demo
1 42b83432ce6be5d8b52c9e527066f9b1
2 40e7f977b945e809edb11ee65f82d2ac
3 dcfe2330d7220797e684ba6163487466
4 98f20e43519c4f750e1c0f08589bcb11
5 662fc05a2df320fef514b3ebc7e62970

$ java Crack dcfe2330d7220797e684ba6163487466 2
-2 42b83432ce6be5d8b52c9e527066f9b1
-1 40e7f977b945e809edb11ee65f82d2ac
+0 dcfe2330d7220797e684ba6163487466  <- input
+1 98f20e43519c4f750e1c0f08589bcb11
+2 662fc05a2df320fef514b3ebc7e62970
```

## Why it works

`Random` has only 48 bits of state, however long the token is. `nextBytes()` fills the array with `nextInt()` values, least significant byte first, and each int is the top 32 bits of the state.

1. The first 4 bytes of the token give 32 bits of the state. Only 16 are unknown.
2. Try all 65536 values and keep the one that reproduces the rest of the token.
3. The state update is a linear formula that can be inverted, so step it forwards for later tokens and backwards for earlier ones.

`Crack` needs a hex token of at least 8 bytes, with a length that is a multiple of 4. All tokens must have the same length and come from the same `Random` instance, with nothing else using it in between.

## Fix

Use `SecureRandom`. Its output does not reveal past or future tokens.

```java
private static final SecureRandom RANDOM = new SecureRandom();

byte[] b = new byte[16];
RANDOM.nextBytes(b);
String token = hex(b);
```

## References

- [Predicting the next Math.random() in Java](http://franklinta.com/2014/08/31/predicting-the-next-math-random-in-java/)
- [Predicting Struts CSRF Token (CVE-2014-7809)](https://blog.h3xstream.com/2014/12/predicting-struts-csrf-token-cve-2014.html)
