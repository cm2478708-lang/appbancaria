package com.mycompany.appbancaria;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
/**
 * Capa de persistencia y acceso a datos del sistema bancario.
 * Administra cuentas y movimientos mediante archivos de acceso aleatorio
 * ({@link RandomAccessFile}) con registros de longitud fija y operaciones CRUD
 * completas (alta, consulta, modificación y baja) sincronizadas para acceso
 * concurrente.
 *
 * @author Bilsox
 */
public class BancoDatos {

    // Constantes de longitud de campos (en caracteres; cada char ocupa 2 bytes)
    public static final int LEN_NOMBRE = 50;      // 100 bytes
    public static final int LEN_CORREO = 40;      //  80 bytes
    public static final int LEN_CONTRASENA = 20;  //  40 bytes
    public static final int LEN_CUENTA = 16;      //  32 bytes
    public static final int LEN_NIP = 4;          //   8 bytes
    public static final int LEN_ASUNTO = 50;      // 100 bytes
    public static final int LEN_FECHA = 10;       //  20 bytes (yyyy-MM-dd)

    /** Tamaño fijo en bytes de cada registro en cuentas.dat: 100+80+40+32+8+8+1 = 269 bytes. */
    public static final int TAMANO_REGISTRO_CUENTA =
            (LEN_NOMBRE + LEN_CORREO + LEN_CONTRASENA + LEN_CUENTA + LEN_NIP) * 2 + 8 + 1;

    /** Tamaño fijo en bytes de cada registro en movimientos.dat: 32+32+100+8+20+8+8+1 = 209 bytes. */
    public static final int TAMANO_REGISTRO_MOVIMIENTO =
            (LEN_CUENTA + LEN_CUENTA + LEN_ASUNTO + LEN_FECHA) * 2 + 8 + 8 + 8 + 1;

    // Archivos de acceso aleatorio
    public static final String RUTA_CUENTAS = "cuentas.dat";
    public static final String RUTA_MOVIMIENTOS = "movimientos.dat";

    // Listas sincronizadas en memoria
    private static final List<Cuenta> cuentas = new ArrayList<>();
    private static final List<Transferencia> transferencias = new ArrayList<>();
    private static Cuenta cuentaActual = null;
    private static final Random random = new Random();

    // Inicialización estática al cargar la clase
    static {
        try {
            recargarDesdeArchivos();
            if (cuentas.isEmpty()) {
                Cuenta prueba = new Cuenta(
                        "Usuario Prueba Potro",
                        "prueba@potrobank.mx",
                        "Potro2026",
                        "4000123456789012",
                        "1234",
                        5000.00
                );
                cuentas.add(prueba);
                escribirCuentaEnRAF(0, prueba, true);
            }
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(
                    "No se pudo inicializar el almacenamiento binario: " + ex.getMessage()
            );
        }
    }

    // ---------- Utilidades de longitud fija para RandomAccessFile ----------

    /**
     * Escribe una cadena de longitud exacta en caracteres dentro de un archivo
     * de acceso aleatorio, rellenando con espacios o recortando si excede.
     *
     * @param raf      flujo de acceso aleatorio abierto
     * @param texto    cadena a escribir
     * @param longitud número exacto de caracteres a ocupar
     * @throws IOException si ocurre un error de escritura
     */
    private static void escribirCadenaFija(RandomAccessFile raf, String texto, int longitud)
            throws IOException {
        String valor = (texto == null) ? "" : texto;
        StringBuilder sb = new StringBuilder(valor);
        if (sb.length() > longitud) {
            sb.setLength(longitud);
        } else {
            while (sb.length() < longitud) {
                sb.append(' ');
            }
        }
        raf.writeChars(sb.toString());
    }

    /**
     * Lee una cadena de longitud exacta en caracteres desde un archivo de acceso
     * aleatorio y elimina el relleno de espacios.
     *
     * @param raf      flujo de acceso aleatorio abierto
     * @param longitud número de caracteres a leer
     * @return cadena limpia leída del registro
     * @throws IOException si ocurre un error de lectura
     */
    private static String leerCadenaFija(RandomAccessFile raf, int longitud)
            throws IOException {
        char[] chars = new char[longitud];
        for (int i = 0; i < longitud; i++) {
            chars[i] = raf.readChar();
        }
        return new String(chars).trim();
    }

    // ---------- Carga y sincronización con archivos .dat ----------

    /**
     * Recarga en memoria todas las cuentas y movimientos activos desde los
     * archivos {@code cuentas.dat} y {@code movimientos.dat}.
     *
     * @throws IOException si ocurre un error de lectura
     */
    public static synchronized void recargarDesdeArchivos() throws IOException {
        cuentas.clear();
        transferencias.clear();
        cargarCuentasRAF();
        cargarMovimientosRAF();
    }

    private static void cargarCuentasRAF() throws IOException {
        File archivo = new File(RUTA_CUENTAS);
        if (!archivo.exists()) {
            return;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long totalRegistros = raf.length() / TAMANO_REGISTRO_CUENTA;
            for (int i = 0; i < totalRegistros; i++) {
                raf.seek((long) i * TAMANO_REGISTRO_CUENTA);
                String nombre = leerCadenaFija(raf, LEN_NOMBRE);
                String correo = leerCadenaFija(raf, LEN_CORREO);
                String contrasena = leerCadenaFija(raf, LEN_CONTRASENA);
                String numeroCuenta = leerCadenaFija(raf, LEN_CUENTA);
                String nip = leerCadenaFija(raf, LEN_NIP);
                double saldo = raf.readDouble();
                boolean activo = raf.readBoolean();

                if (activo && !numeroCuenta.isEmpty()) {
                    cuentas.add(new Cuenta(nombre, correo, contrasena, numeroCuenta, nip, saldo));
                }
            }
        }
    }

    private static void cargarMovimientosRAF() throws IOException {
        File archivo = new File(RUTA_MOVIMIENTOS);
        if (!archivo.exists()) {
            return;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long totalRegistros = raf.length() / TAMANO_REGISTRO_MOVIMIENTO;
            for (int i = 0; i < totalRegistros; i++) {
                raf.seek((long) i * TAMANO_REGISTRO_MOVIMIENTO);
                String emisor = leerCadenaFija(raf, LEN_CUENTA);
                String destino = leerCadenaFija(raf, LEN_CUENTA);
                String asunto = leerCadenaFija(raf, LEN_ASUNTO);
                double monto = raf.readDouble();
                String fechaTxt = leerCadenaFija(raf, LEN_FECHA);
                double saldoRestante = raf.readDouble();
                double saldoDestino = raf.readDouble();
                boolean activo = raf.readBoolean();

                if (activo && !emisor.isEmpty()) {
                    transferencias.add(new Transferencia(
                            emisor,
                            destino,
                            asunto,
                            monto,
                            LocalDate.parse(fechaTxt),
                            saldoRestante,
                            saldoDestino
                    ));
                }
            }
        }
    }

    private static void escribirCuentaEnRAF(int indiceFisico, Cuenta c, boolean activo)
            throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(RUTA_CUENTAS, "rw")) {
            raf.seek((long) indiceFisico * TAMANO_REGISTRO_CUENTA);
            escribirCadenaFija(raf, c.getNombreCompleto(), LEN_NOMBRE);
            escribirCadenaFija(raf, c.getCorreo(), LEN_CORREO);
            escribirCadenaFija(raf, c.getContrasena(), LEN_CONTRASENA);
            escribirCadenaFija(raf, c.getNumeroCuenta(), LEN_CUENTA);
            escribirCadenaFija(raf, c.getNipCuenta(), LEN_NIP);
            raf.writeDouble(c.getSaldo());
            raf.writeBoolean(activo);
        }
    }

    private static void escribirMovimientoEnRAF(int indiceFisico, Transferencia t, boolean activo)
            throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(RUTA_MOVIMIENTOS, "rw")) {
            raf.seek((long) indiceFisico * TAMANO_REGISTRO_MOVIMIENTO);
            escribirCadenaFija(raf, t.getEmisor(), LEN_CUENTA);
            escribirCadenaFija(raf, t.getDestino(), LEN_CUENTA);
            escribirCadenaFija(raf, t.getAsunto(), LEN_ASUNTO);
            raf.writeDouble(t.getMonto());
            escribirCadenaFija(raf, t.getFecha().toString(), LEN_FECHA);
            raf.writeDouble(t.getSaldoRestante());
            raf.writeDouble(t.getSaldoDestino());
            raf.writeBoolean(activo);
        }
    }

    /**
     * Localiza la posición física (índice de registro) de una cuenta activa
     * dentro de {@code cuentas.dat}.
     *
     * @param numeroCuenta número de cuenta de 16 dígitos
     * @return índice físico del registro, o {@code -1} si no se encuentra
     * @throws IOException si ocurre un error de lectura
     */
    private static int buscarIndiceFisicoCuenta(String numeroCuenta) throws IOException {
        File archivo = new File(RUTA_CUENTAS);
        if (!archivo.exists()) {
            return -1;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long totalRegistros = raf.length() / TAMANO_REGISTRO_CUENTA;
            long offsetCuenta = (long) (LEN_NOMBRE + LEN_CORREO + LEN_CONTRASENA) * 2;
            long offsetActivo = TAMANO_REGISTRO_CUENTA - 1;

            for (int i = 0; i < totalRegistros; i++) {
                long base = (long) i * TAMANO_REGISTRO_CUENTA;
                raf.seek(base + offsetActivo);
                boolean activo = raf.readBoolean();
                if (!activo) {
                    continue;
                }
                raf.seek(base + offsetCuenta);
                String num = leerCadenaFija(raf, LEN_CUENTA);
                if (num.equals(numeroCuenta)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Convierte el índice lógico de un movimiento activo en su posición física
     * real dentro de {@code movimientos.dat}.
     *
     * @param indiceLogico posición dentro de la lista de transferencias activas
     * @return índice físico en el archivo, o {@code -1} si no existe
     * @throws IOException si ocurre un error de lectura
     */
    private static int buscarIndiceFisicoMovimiento(int indiceLogico) throws IOException {
        File archivo = new File(RUTA_MOVIMIENTOS);
        if (!archivo.exists() || indiceLogico < 0) {
            return -1;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long totalRegistros = raf.length() / TAMANO_REGISTRO_MOVIMIENTO;
            long offsetActivo = TAMANO_REGISTRO_MOVIMIENTO - 1;
            int activosVistos = 0;

            for (int i = 0; i < totalRegistros; i++) {
                raf.seek((long) i * TAMANO_REGISTRO_MOVIMIENTO + offsetActivo);
                if (raf.readBoolean()) {
                    if (activosVistos == indiceLogico) {
                        return i;
                    }
                    activosVistos++;
                }
            }
        }
        return -1;
    }

    // ---------- CRUD Registro 1: Cuentas (Alta, Consulta, Modificación, Baja) ----------

    /**
     * Crea una cuenta nueva con saldo inicial $0.00 y la persiste al final de
     * {@code cuentas.dat} (Operación de Alta).
     *
     * @param nombreCompleto nombre y apellidos del titular
     * @param correo         correo electrónico único
     * @param contrasena     contraseña de acceso
     * @return la {@link Cuenta} recién creada
     */
    public static synchronized Cuenta registrarCuenta(
            String nombreCompleto,
            String correo,
            String contrasena) {

        if (existeCorreo(correo)) {
            throw new IllegalArgumentException("El correo ya está registrado.");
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

        agregarCuentaExistente(nueva);
        return nueva;
    }

    /**
     * Da de alta una cuenta ya construida (usado tanto en registro como en
     * importación desde CSV) escribiéndola al final de {@code cuentas.dat}.
     *
     * @param nueva objeto {@link Cuenta} a persistir
     */
    public static synchronized void agregarCuentaExistente(Cuenta nueva) {
        if (existeNumeroCuenta(nueva.getNumeroCuenta()) || existeCorreo(nueva.getCorreo())) {
            throw new IllegalArgumentException("La cuenta o el correo ya existen.");
        }
        try {
            File archivo = new File(RUTA_CUENTAS);
            int siguienteIndice = archivo.exists()
                    ? (int) (archivo.length() / TAMANO_REGISTRO_CUENTA)
                    : 0;
            escribirCuentaEnRAF(siguienteIndice, nueva, true);
            cuentas.add(nueva);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "No se pudo guardar la cuenta en " + RUTA_CUENTAS + ": " + ex.getMessage(),
                    ex
            );
        }
    }

    /**
     * Consulta directa de una cuenta por su número (Operación de Consulta).
     *
     * @param numeroCuenta número de cuenta de 16 dígitos
     * @return la {@link Cuenta} encontrada o {@code null} si no existe
     */
    public static synchronized Cuenta buscarCuenta(String numeroCuenta) {
        for (Cuenta c : cuentas) {
            if (c.getNumeroCuenta().equals(numeroCuenta)) {
                return c;
            }
        }
        return null;
    }

    /**
     * Consulta un registro activo directamente desde {@code cuentas.dat} por
     * posición física mediante {@code seek()} (Operación de Consulta directa).
     *
     * @param indiceFisico posición del registro en el archivo binario
     * @return la {@link Cuenta} almacenada en esa posición, o {@code null} si está dada de baja
     * @throws IOException si ocurre un error de lectura
     */
    public static synchronized Cuenta consultarCuentaRAF(int indiceFisico) throws IOException {
        File archivo = new File(RUTA_CUENTAS);
        if (!archivo.exists() || indiceFisico < 0) {
            return null;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long posicion = (long) indiceFisico * TAMANO_REGISTRO_CUENTA;
            if (posicion + TAMANO_REGISTRO_CUENTA > raf.length()) {
                return null;
            }
            raf.seek(posicion);
            String nombre = leerCadenaFija(raf, LEN_NOMBRE);
            String correo = leerCadenaFija(raf, LEN_CORREO);
            String contrasena = leerCadenaFija(raf, LEN_CONTRASENA);
            String numeroCuenta = leerCadenaFija(raf, LEN_CUENTA);
            String nip = leerCadenaFija(raf, LEN_NIP);
            double saldo = raf.readDouble();
            boolean activo = raf.readBoolean();
            return activo ? new Cuenta(nombre, correo, contrasena, numeroCuenta, nip, saldo) : null;
        }
    }

    /**
     * Modifica los datos de una cuenta existente directamente en su posición
     * fija dentro de {@code cuentas.dat} (Operación de Modificación).
     *
     * @param numeroCuenta número de cuenta a modificar
     * @param nuevoNombre  nuevo nombre completo
     * @param nuevoCorreo  nuevo correo electrónico
     * @param nuevoNip     nuevo NIP de 4 dígitos
     * @param nuevoSaldo   nuevo saldo de la cuenta
     * @return {@code true} si se actualizó correctamente, {@code false} si no existe
     */
    public static synchronized boolean modificarCuenta(
            String numeroCuenta,
            String nuevoNombre,
            String nuevoCorreo,
            String nuevoNip,
            double nuevoSaldo) {

        Cuenta c = buscarCuenta(numeroCuenta);
        if (c == null) {
            return false;
        }

        try {
            int indiceFisico = buscarIndiceFisicoCuenta(numeroCuenta);
            if (indiceFisico == -1) {
                return false;
            }

            c.setNombreCompleto(nuevoNombre.trim());
            c.setCorreo(nuevoCorreo.trim());
            c.setNipCuenta(nuevoNip.trim());
            c.setSaldo(nuevoSaldo);

            escribirCuentaEnRAF(indiceFisico, c, true);
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo modificar la cuenta: " + ex.getMessage(), ex);
        }
    }

    /**
     * Realiza la baja lógica de una cuenta marcando su bandera {@code activo = false}
     * directamente en {@code cuentas.dat} (Operación de Baja).
     *
     * @param numeroCuenta número de cuenta a eliminar
     * @return {@code true} si la cuenta fue dada de baja, {@code false} si no existe
     */
    public static synchronized boolean eliminarCuenta(String numeroCuenta) {
        Cuenta c = buscarCuenta(numeroCuenta);
        if (c == null) {
            return false;
        }

        try {
            int indiceFisico = buscarIndiceFisicoCuenta(numeroCuenta);
            if (indiceFisico == -1) {
                return false;
            }

            try (RandomAccessFile raf = new RandomAccessFile(RUTA_CUENTAS, "rw")) {
                long offsetActivo = (long) indiceFisico * TAMANO_REGISTRO_CUENTA
                        + (TAMANO_REGISTRO_CUENTA - 1);
                raf.seek(offsetActivo);
                raf.writeBoolean(false);
            }

            cuentas.remove(c);
            if (cuentaActual != null && cuentaActual.getNumeroCuenta().equals(numeroCuenta)) {
                cuentaActual = null;
            }
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo eliminar la cuenta: " + ex.getMessage(), ex);
        }
    }

    // ---------- CRUD Registro 2: Movimientos (Alta, Consulta, Modificación, Baja) ----------

    /**
     * Actualiza los saldos de emisor y receptor en {@code cuentas.dat} y da de
     * alta el nuevo movimiento en {@code movimientos.dat} (Operación de Alta).
     *
     * @param t transferencia realizada
     */
    public static synchronized void registrarTransferencia(Transferencia t) {
        try {
            // Actualizar saldos en cuentas.dat mediante acceso aleatorio
            int idxEmisor = buscarIndiceFisicoCuenta(t.getEmisor());
            Cuenta emisor = buscarCuenta(t.getEmisor());
            if (idxEmisor != -1 && emisor != null) {
                escribirCuentaEnRAF(idxEmisor, emisor, true);
            }

            int idxDestino = buscarIndiceFisicoCuenta(t.getDestino());
            Cuenta destino = buscarCuenta(t.getDestino());
            if (idxDestino != -1 && destino != null) {
                escribirCuentaEnRAF(idxDestino, destino, true);
            }

            // Escribir el movimiento al final de movimientos.dat
            File archivoMov = new File(RUTA_MOVIMIENTOS);
            int siguienteIndice = archivoMov.exists()
                    ? (int) (archivoMov.length() / TAMANO_REGISTRO_MOVIMIENTO)
                    : 0;
            escribirMovimientoEnRAF(siguienteIndice, t, true);
            transferencias.add(t);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la transferencia.", ex);
        }
    }

    /**
     * Consulta un movimiento activo directamente desde {@code movimientos.dat}
     * usando acceso aleatorio (Operación de Consulta directa).
     *
     * @param indiceFisico posición del registro en {@code movimientos.dat}
     * @return la {@link Transferencia} leída, o {@code null} si está dada de baja
     * @throws IOException si ocurre un error de lectura
     */
    public static synchronized Transferencia consultarMovimientoRAF(int indiceFisico)
            throws IOException {
        File archivo = new File(RUTA_MOVIMIENTOS);
        if (!archivo.exists() || indiceFisico < 0) {
            return null;
        }
        try (RandomAccessFile raf = new RandomAccessFile(archivo, "r")) {
            long posicion = (long) indiceFisico * TAMANO_REGISTRO_MOVIMIENTO;
            if (posicion + TAMANO_REGISTRO_MOVIMIENTO > raf.length()) {
                return null;
            }
            raf.seek(posicion);
            String emisor = leerCadenaFija(raf, LEN_CUENTA);
            String destino = leerCadenaFija(raf, LEN_CUENTA);
            String asunto = leerCadenaFija(raf, LEN_ASUNTO);
            double monto = raf.readDouble();
            String fechaTxt = leerCadenaFija(raf, LEN_FECHA);
            double saldoRestante = raf.readDouble();
            double saldoDestino = raf.readDouble();
            boolean activo = raf.readBoolean();

            return activo
                    ? new Transferencia(emisor, destino, asunto, monto,
                            LocalDate.parse(fechaTxt), saldoRestante, saldoDestino)
                    : null;
        }
    }

    /**
     * Modifica el asunto de una transferencia existente directamente en
     * {@code movimientos.dat} (Operación de Modificación).
     *
     * @param indiceLogico posición del movimiento en la lista de transferencias activas
     * @param nuevoAsunto  nuevo concepto o asunto
     * @return {@code true} si se modificó con éxito, {@code false} si el índice no es válido
     */
    public static synchronized boolean modificarAsuntoMovimiento(
            int indiceLogico,
            String nuevoAsunto) {

        if (indiceLogico < 0 || indiceLogico >= transferencias.size()) {
            return false;
        }

        try {
            int indiceFisico = buscarIndiceFisicoMovimiento(indiceLogico);
            if (indiceFisico == -1) {
                return false;
            }

            Transferencia actual = transferencias.get(indiceLogico);
            Transferencia actualizada = new Transferencia(
                    actual.getEmisor(),
                    actual.getDestino(),
                    nuevoAsunto.trim(),
                    actual.getMonto(),
                    actual.getFecha(),
                    actual.getSaldoRestante(),
                    actual.getSaldoDestino()
            );

            escribirMovimientoEnRAF(indiceFisico, actualizada, true);
            transferencias.set(indiceLogico, actualizada);
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo modificar el movimiento: " + ex.getMessage(), ex);
        }
    }

    /**
     * Realiza la baja lógica de una transferencia marcando su bandera
     * {@code activo = false} en {@code movimientos.dat} (Operación de Baja).
     *
     * @param indiceLogico posición del movimiento en la lista activa
     * @return {@code true} si se eliminó correctamente, {@code false} si no existe
     */
    public static synchronized boolean eliminarMovimiento(int indiceLogico) {
        if (indiceLogico < 0 || indiceLogico >= transferencias.size()) {
            return false;
        }

        try {
            int indiceFisico = buscarIndiceFisicoMovimiento(indiceLogico);
            if (indiceFisico == -1) {
                return false;
            }

            try (RandomAccessFile raf = new RandomAccessFile(RUTA_MOVIMIENTOS, "rw")) {
                long offsetActivo = (long) indiceFisico * TAMANO_REGISTRO_MOVIMIENTO
                        + (TAMANO_REGISTRO_MOVIMIENTO - 1);
                raf.seek(offsetActivo);
                raf.writeBoolean(false);
            }

            transferencias.remove(indiceLogico);
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo eliminar el movimiento: " + ex.getMessage(), ex);
        }
    }

    // ---------- Consultas de listas ----------

    /**
     * Devuelve una copia de todas las transferencias activas.
     *
     * @return lista de transferencias
     */
    public static synchronized List<Transferencia> getTransferencias() {
        return new ArrayList<>(transferencias);
    }

    /**
     * Devuelve los movimientos en los que participó una cuenta como emisor o receptor.
     *
     * @param numeroCuenta número de cuenta a consultar
     * @return lista de movimientos filtrados
     */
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

    /**
     * Genera un número de cuenta único de 16 dígitos que no inicia en cero.
     *
     * @return número de cuenta de 16 dígitos
     */
    public static synchronized String generarNumeroCuentaUnico() {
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

    /**
     * Genera un NIP numérico aleatorio de 4 dígitos.
     *
     * @return NIP de 4 dígitos
     */
    public static String generarNipAleatorio() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    // ---------- Validaciones de existencia e inicio de sesión ----------

    /**
     * Verifica si ya existe una cuenta activa con el número especificado.
     *
     * @param numeroCuenta número de cuenta de 16 dígitos
     * @return {@code true} si existe
     */
    public static synchronized boolean existeNumeroCuenta(String numeroCuenta) {
        for (Cuenta c : cuentas) {
            if (c.getNumeroCuenta().equals(numeroCuenta)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica si ya existe una cuenta activa con el correo especificado.
     *
     * @param correo dirección de correo
     * @return {@code true} si ya está registrado
     */
    public static synchronized boolean existeCorreo(String correo) {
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

    /**
     * Valida credenciales e inicia sesión con correo o número de cuenta.
     *
     * @param usuarioOCuenta correo electrónico o número de cuenta
     * @param contrasena     contraseña de la cuenta
     * @return la {@link Cuenta} autenticada, o {@code null} si los datos son incorrectos
     */
    public static synchronized Cuenta iniciarSesion(
            String usuarioOCuenta,
            String contrasena) {

        if (usuarioOCuenta == null || contrasena == null) {
            return null;
        }

        String entrada = usuarioOCuenta.trim();
        for (Cuenta c : cuentas) {
            boolean coincideIdentificador =
                    c.getNumeroCuenta().equals(entrada)
                    || c.getCorreo().equalsIgnoreCase(entrada);
            boolean coincideContrasena = c.getContrasena().equals(contrasena);

            if (coincideIdentificador && coincideContrasena) {
                cuentaActual = c;
                return c;
            }
        }
        return null;
    }

    // ---------- Getters y utilidades ----------

    /**
     * Devuelve la lista de cuentas activas en el sistema.
     *
     * @return lista de cuentas
     */
    public static synchronized List<Cuenta> getCuentas() {
        return new ArrayList<>(cuentas);
    }

    /**
     * Devuelve la cuenta con sesión iniciada actualmente.
     *
     * @return cuenta actual o {@code null}
     */
    public static synchronized Cuenta getCuentaActual() {
        return cuentaActual;
    }

    /**
     * Cierra la sesión actual en memoria.
     */
    public static synchronized void cerrarSesion() {
        cuentaActual = null;
    }

    /**
     * Sincroniza en {@code cuentas.dat} los datos actuales de todas las cuentas
     * activas en memoria.
     */
    public static synchronized void guardarDatos() {
        try {
            for (Cuenta c : cuentas) {
                int idx = buscarIndiceFisicoCuenta(c.getNumeroCuenta());
                if (idx != -1) {
                    escribirCuentaEnRAF(idx, c, true);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "No se pudieron guardar los cambios en " + RUTA_CUENTAS,
                    ex
            );
        }
    }
}