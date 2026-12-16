package cl.duoc.prestaaula.usuarios.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hash PBKDF2 con sal individual (mismo formato que usaba la app con Room):
 * pbkdf2$iteraciones$sal$hash. Solo usa Java estándar, sin dependencias extra.
 */
public final class ClaveSegura {

    private static final int ITERACIONES = 120_000;
    private static final int BYTES_HASH = 32;

    private ClaveSegura() {
    }

    public static String generar(String clave) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        byte[] hash = derivar(clave, sal, ITERACIONES);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERACIONES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    public static boolean verificar(String clave, String almacenada) {
        if (clave == null || almacenada == null) return false;
        String[] campos = almacenada.split("\\$");
        if (campos.length != 4 || !campos[0].equals("pbkdf2")) return false;
        try {
            int iteraciones = Integer.parseInt(campos[1]);
            if (iteraciones < 10_000 || iteraciones > 500_000) return false;
            byte[] sal = Base64.getDecoder().decode(campos[2]);
            byte[] esperado = Base64.getDecoder().decode(campos[3]);
            return esperado.length == BYTES_HASH && MessageDigest.isEqual(esperado, derivar(clave, sal, iteraciones));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(String clave, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, BYTES_HASH * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        } finally {
            spec.clearPassword();
        }
    }
}
