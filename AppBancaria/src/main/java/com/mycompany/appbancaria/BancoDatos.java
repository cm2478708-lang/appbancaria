package com.mycompany.appbancaria;

/**
 *
 * @author Bilsox
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BancoDatos {

    private static final List<Cuenta> cuentas = new ArrayList<>();
    private static Cuenta cuentaActual = null;
    private static final Random random = new Random();

    //cuenta demo
    static {
        cuentas.add(new Cuenta(
                "Usuario Prueba Potro",
                "prueba@potrobank.mx",
                "Potro2026",
                "4000123456789012",
                "1234",
                5000.00
        ));
    }

    /**
     * Genera un número de cuenta único de 16 dígitos usando un ciclo for y nextInt(10).
     */
    public static String generarNumeroCuentaUnico() {
        String numeroGenerado;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                int digito = random.nextInt(10);
                // Evitamos que el primer dígito sea 0 para que siempre tenga 16 cifras reales
                if (i == 0 && digito == 0) {
                    digito = random.nextInt(9) + 1;
                }
                sb.append(digito);
            }
            numeroGenerado = sb.toString();
        } while (existeNumeroCuenta(numeroGenerado));

        return numeroGenerado;
    }

    /**
     * Genera un NIP aleatorio de 4 dígitos (conservando ceros a la izquierda si salen).
     */
    public static String generarNipAleatorio() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    public static boolean existeNumeroCuenta(String numeroCuenta) {
        for (Cuenta c : cuentas) {
            if (c.getNumeroCuenta().equals(numeroCuenta)) {
                return true;
            }
        }
        return false;
    }

    public static boolean existeCorreo(String correo) {
        for (Cuenta c : cuentas) {
            if (c.getCorreo().equalsIgnoreCase(correo.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Crea, guarda y devuelve la nueva cuenta registrada.
     */
    public static Cuenta registrarCuenta(String nombreCompleto, String correo, String contrasena) {
        String numCuenta = generarNumeroCuentaUnico();
        String nip = generarNipAleatorio();
        Cuenta nueva = new Cuenta(nombreCompleto.trim(), correo.trim(), contrasena, numCuenta, nip, 0.00);
        cuentas.add(nueva);
        return nueva;
    }

    /**
     * Valida el inicio de sesión aceptando tanto Número de Cuenta como Correo.
     */
    public static Cuenta iniciarSesion(String usuarioOCuenta, String contrasena) {
        String entrada = usuarioOCuenta.trim();
        for (Cuenta c : cuentas) {
            boolean coincideIdentificador = c.getNumeroCuenta().equals(entrada) || c.getCorreo().equalsIgnoreCase(entrada);
            if (coincideIdentificador && c.getContrasena().equals(contrasena)) {
                cuentaActual = c;
                return c;
            }
        }
        return null;
    }

    public static List<Cuenta> getCuentas() {
        return cuentas;
    }

    public static Cuenta getCuentaActual() {
        return cuentaActual;
    }

    public static void cerrarSesion() {
        cuentaActual = null;
    }
}
