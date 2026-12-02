package com.mycompany.appbancaria;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Random;

public class BancoDatos {

    private static final List<Cuenta> cuentas = new ArrayList<>();
    private static final List<Transferencia> transferencias = new ArrayList<>();
    private static Cuenta cuentaActual = null;
    private static final Random random = new Random();

    private static final Path ARCHIVO = Paths.get("usuarios.txt");

    
    static {
        try {
            if (Files.exists(ARCHIVO)) {
                cargarArchivo();
            } else {
                
                cuentas.add(new Cuenta(
                        "Usuario Prueba Potro",
                        "prueba@potrobank.mx",
                        "Potro2026",
                        "4000123456789012",
                        "1234",
                        5000.00
                ));

                guardarArchivo();
            }
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(
                    "No se pudo cargar la base de datos: " + ex.getMessage()
            );
        }
    }

   
    private static String codificar(String texto) {
        return Base64.getEncoder().encodeToString(
                texto.getBytes(StandardCharsets.UTF_8)
        );
    }

    
    private static String decodificar(String texto) {
        return new String(
                Base64.getDecoder().decode(texto),
                StandardCharsets.UTF_8
        );
    }

    
    private static void cargarArchivo() throws IOException {

        List<String> lineas = Files.readAllLines(
                ARCHIVO,
                StandardCharsets.UTF_8
        );

        for (String linea : lineas) {

            if (linea.trim().isEmpty()) {
                continue;
            }

            try {
                String[] datos = linea.split("\t", -1);

                if (datos.length != 6) {
                    continue;
                }

                String nombre = decodificar(datos[0]);
                String correo = decodificar(datos[1]);
                String contrasena = decodificar(datos[2]);
                String numeroCuenta = decodificar(datos[3]);
                String nip = decodificar(datos[4]);
                double saldo = Double.parseDouble(datos[5]);

                Cuenta cuenta = new Cuenta(
                        nombre,
                        correo,
                        contrasena,
                        numeroCuenta,
                        nip,
                        saldo
                );

                cuentas.add(cuenta);

            } catch (IllegalArgumentException ex) {
                System.err.println("Se omitio un registro dañado: " + ex.getMessage());
            }
        }
    }

    
    private static synchronized void guardarArchivo() throws IOException {

        List<String> lineas = new ArrayList<>();

        for (Cuenta c : cuentas) {

            String linea
                    = codificar(c.getNombreCompleto()) + "\t"
                    + codificar(c.getCorreo()) + "\t"
                    + codificar(c.getContrasena()) + "\t"
                    + codificar(c.getNumeroCuenta()) + "\t"
                    + codificar(c.getNipCuenta()) + "\t"
                    + Double.toString(c.getSaldo());

            lineas.add(linea);
        }

        Files.write(
                ARCHIVO,
                lineas,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
    }

    
    public static String generarNumeroCuentaUnico() {

        String numeroGenerado;

        do {
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < 16; i++) {

                int digito = random.nextInt(10);

                if (i == 0 && digito == 0) {
                    digito = random.nextInt(9) + 1;
                }

                sb.append(digito);
            }

            numeroGenerado = sb.toString();

        } while (existeNumeroCuenta(numeroGenerado));

        return numeroGenerado;
    }

    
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

        if (correo == null) {
            return false;
        }

        for (Cuenta c : cuentas) {

            if (c.getCorreo().equalsIgnoreCase(correo.trim())) {
                return true;
            }
        }

        return false;
    }

    
    public static synchronized Cuenta registrarCuenta(
            String nombreCompleto,
            String correo,
            String contrasena) {

        if (existeCorreo(correo)) {
            throw new IllegalArgumentException("El correo ya esta registrado.");
        }

        String numCuenta = generarNumeroCuentaUnico();
        String nip = generarNipAleatorio();

        Cuenta nueva = new Cuenta(
                nombreCompleto.trim(),
                correo.trim(),
                contrasena,
                numCuenta,
                nip,
                0.00
        );

        cuentas.add(nueva);

        try {
            guardarArchivo();
        } catch (IOException ex) {

            
            cuentas.remove(nueva);

            throw new IllegalStateException(
                    "No se pudieron guardar los datos en usuarios.txt.",
                    ex
            );
        }

        return nueva;
    }

 
    public static Cuenta iniciarSesion(
            String usuarioOCuenta,
            String contrasena) {

        if (usuarioOCuenta == null || contrasena == null) {
            return null;
        }

        String entrada = usuarioOCuenta.trim();

        for (Cuenta c : cuentas) {

            boolean coincideIdentificador
                    = c.getNumeroCuenta().equals(entrada)
                    || c.getCorreo().equalsIgnoreCase(entrada);

            boolean coincideContrasena
                    = c.getContrasena().equals(contrasena);

            if (coincideIdentificador && coincideContrasena) {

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
    public static void guardarDatos() {

        try {
            guardarArchivo();
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "No se pudieron guardar los cambios.",
                    ex
            );
        }
    }
    
    public static void agregarTransferencia(Transferencia t){
        transferencias.add(t);
    }
}