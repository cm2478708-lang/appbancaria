package com.mycompany.appbancaria;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BancoDatos {

    // Listas en memoria
    private static final List<Cuenta> cuentas = new ArrayList<>();
    private static final List<Transferencia> transferencias = new ArrayList<>();
    private static Cuenta cuentaActual = null;
    private static final Random random = new Random();

    // Archivos donde se guardan los datos
    private static final Path ARCHIVO = Paths.get("usuarios.txt");
    private static final Path ARCHIVO_MOV = Paths.get("movimientos.txt");

    // Se ejecuta una sola vez al iniciar: carga los archivos
    static {
        try {
            if (Files.exists(ARCHIVO)) {
                cargarArchivo();
            } else {
                // Si no hay archivo, crea un usuario de prueba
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
            cargarMovimientos();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(
                    "No se pudo cargar la base de datos: " + ex.getMessage()
            );
        }
    }

    // ---------- Codificar / decodificar (Base64) ----------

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

    // ---------- Usuarios (usuarios.txt) ----------

    // Lee usuarios.txt y llena la lista de cuentas
    private static void cargarArchivo() throws IOException {

        List<String> lineas = Files.readAllLines(ARCHIVO, StandardCharsets.UTF_8);

        for (String linea : lineas) {

            if (linea.trim().isEmpty()) {
                continue;
            }

            try {
                String[] datos = linea.split("\t", -1);

                // Cada línea debe tener 6 campos
                if (datos.length != 6) {
                    continue;
                }

                String nombre = decodificar(datos[0]);
                String correo = decodificar(datos[1]);
                String contrasena = decodificar(datos[2]);
                String numeroCuenta = decodificar(datos[3]);
                String nip = decodificar(datos[4]);
                double saldo = Double.parseDouble(datos[5]);

                cuentas.add(new Cuenta(nombre, correo, contrasena, numeroCuenta, nip, saldo));

            } catch (IllegalArgumentException ex) {
                System.err.println("Se omitio un registro dañado: " + ex.getMessage());
            }
        }
    }

    // Guarda todas las cuentas en usuarios.txt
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

    // ---------- Movimientos (movimientos.txt) ----------

    // Convierte una transferencia en una línea de texto
    private static String lineaMovimiento(Transferencia t) {
        return codificar(t.getEmisor()) + "\t"
                + codificar(t.getDestino()) + "\t"
                + codificar(t.getAsunto()) + "\t"
                + t.getMonto() + "\t"
                + t.getFecha() + "\t"
                + t.getSaldoRestante() + "\t"
                + t.getSaldoDestino();
    }

    // Lee movimientos.txt y llena la lista de transferencias
    private static void cargarMovimientos() throws IOException {

        if (!Files.exists(ARCHIVO_MOV)) {
            return;
        }

        List<String> lineas = Files.readAllLines(ARCHIVO_MOV, StandardCharsets.UTF_8);

        for (String linea : lineas) {

            if (linea.trim().isEmpty()) {
                continue;
            }

            try {
                String[] d = linea.split("\t", -1);

                // Cada línea debe tener 7 campos
                if (d.length != 7) {
                    continue;
                }

                transferencias.add(new Transferencia(
                        decodificar(d[0]),
                        decodificar(d[1]),
                        decodificar(d[2]),
                        Double.parseDouble(d[3]),
                        LocalDate.parse(d[4]),
                        Double.parseDouble(d[5]),
                        Double.parseDouble(d[6])
                ));

            } catch (IllegalArgumentException | DateTimeException ex) {
                System.err.println("Se omitio un movimiento dañado: " + ex.getMessage());
            }
        }
    }

    // Guarda los saldos y agrega el movimiento al archivo
    public static synchronized void registrarTransferencia(Transferencia t) {
        try {
            guardarArchivo();
            Files.write(
                    ARCHIVO_MOV,
                    Collections.singletonList(lineaMovimiento(t)),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
            transferencias.add(t);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la transferencia.", ex);
        }
    }

    // Todos los movimientos (para el panel admin)
    public static synchronized List<Transferencia> getTransferencias() {
        return new ArrayList<>(transferencias);
    }

    // Movimientos donde la cuenta envió o recibió dinero
    public static synchronized List<Transferencia> getMovimientosDe(String numeroCuenta) {

        List<Transferencia> resultado = new ArrayList<>();

        for (Transferencia t : transferencias) {
            if (t.getEmisor().equals(numeroCuenta) || t.getDestino().equals(numeroCuenta)) {
                resultado.add(t);
            }
        }

        return resultado;
    }

    // ---------- Generadores ----------

    // Genera un número de cuenta de 16 dígitos que no exista
    public static String generarNumeroCuentaUnico() {

        String numeroGenerado;

        do {
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < 16; i++) {

                int digito = random.nextInt(10);

                // El primer dígito no puede ser 0
                if (i == 0 && digito == 0) {
                    digito = random.nextInt(9) + 1;
                }

                sb.append(digito);
            }

            numeroGenerado = sb.toString();

        } while (existeNumeroCuenta(numeroGenerado));

        return numeroGenerado;
    }

    // Genera un NIP de 4 dígitos
    public static String generarNipAleatorio() {

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < 4; i++) {
            sb.append(random.nextInt(10));
        }

        return sb.toString();
    }

    // ---------- Búsquedas ----------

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

    // Busca una cuenta por su número (null si no existe)
    public static synchronized Cuenta buscarCuenta(String numeroCuenta) {

        for (Cuenta c : cuentas) {
            if (c.getNumeroCuenta().equals(numeroCuenta)) {
                return c;
            }
        }

        return null;
    }

    // ---------- Registro e inicio de sesión ----------

    // Crea una cuenta nueva con saldo 0 y la guarda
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
            // Si falla el guardado, la quitamos de la lista
            cuentas.remove(nueva);

            throw new IllegalStateException(
                    "No se pudieron guardar los datos en usuarios.txt.",
                    ex
            );
        }

        return nueva;
    }

    // Inicia sesión con correo o número de cuenta + contraseña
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

    // ---------- Getters y utilidades ----------

    public static List<Cuenta> getCuentas() {
        return cuentas;
    }

    public static Cuenta getCuentaActual() {
        return cuentaActual;
    }

    public static void cerrarSesion() {
        cuentaActual = null;
    }

    // Guarda los datos de las cuentas en el archivo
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
}