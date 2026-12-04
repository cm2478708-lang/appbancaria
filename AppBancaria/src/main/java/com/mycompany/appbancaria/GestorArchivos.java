/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
/**
 * Clase encargada de la importación y exportación de reportes en texto (.csv),
 * respaldo y restauración binaria (.bak) mediante flujos de bytes, y
 * administración de archivos (mover y borrar) con NIO (Unidad II).
 *
 * @author Bilsox
 */
public class GestorArchivos {

    private static final Path CARPETA_RECIBOS = Paths.get("recibos");
    private static final Path CARPETA_ARCHIVADOS = Paths.get("recibos", "archivados");

    // ---------- 1. Flujos de caracteres secuenciales (Exportar / Importar CSV) ----------

    /**
     * Exporta el historial de transferencias y el listado de cuentas activas a
     * un archivo de texto separado por comas (.csv) usando {@link FileWriter} y
     * {@link BufferedWriter}.
     *
     * @param destino ruta del archivo {@code .csv} donde se guardará el reporte
     * @throws IOException si ocurre un error de escritura
     */
    public static void exportarReporteCSV(Path destino) throws IOException {
        synchronized (BancoDatos.class) {
            try (BufferedWriter writer = new BufferedWriter(
                    new FileWriter(destino.toFile(), StandardCharsets.UTF_8))) {

                writer.write("SECCION,CAMPO1,CAMPO2,CAMPO3,CAMPO4,CAMPO5,CAMPO6");
                writer.newLine();

                for (Cuenta c : BancoDatos.getCuentas()) {
                    writer.write(String.join(",",
                            "CUENTA",
                            limpiarCsv(c.getNombreCompleto()),
                            limpiarCsv(c.getCorreo()),
                            limpiarCsv(c.getNumeroCuenta()),
                            limpiarCsv(c.getNipCuenta()),
                            String.format("%.2f", c.getSaldo()),
                            "ACTIVA"
                    ));
                    writer.newLine();
                }

                for (Transferencia t : BancoDatos.getTransferencias()) {
                    writer.write(String.join(",",
                            "MOVIMIENTO",
                            limpiarCsv(t.getFecha().toString()),
                            limpiarCsv(t.getEmisor()),
                            limpiarCsv(t.getDestino()),
                            limpiarCsv(t.getAsunto()),
                            String.format("%.2f", t.getMonto()),
                            String.format("%.2f", t.getSaldoRestante())
                    ));
                    writer.newLine();
                }
            }
        }
    }

    /**
     * Importa cuentas desde un archivo de texto {@code .csv} utilizando
     * {@link FileReader} y {@link BufferedReader}, validando cada línea con
     * {@link ValidadorRegex} antes de registrarla en {@link BancoDatos}.
     * <p>
     * Formato aceptado por línea:
     * {@code NombreCompleto,Correo,Contrasena[,SaldoInicial]}
     * </p>
     *
     * @param origen ruta del archivo {@code .csv} a importar
     * @return resumen textual con el número de cuentas importadas y las omitidas
     * @throws IOException si ocurre un error al leer el archivo
     */
    public static String importarCuentasCSV(Path origen) throws IOException {
        int importadas = 0;
        int omitidas = 0;
        StringBuilder detalleErrores = new StringBuilder();

        synchronized (BancoDatos.class) {
            try (BufferedReader reader = new BufferedReader(
                    new FileReader(origen.toFile(), StandardCharsets.UTF_8))) {

                String linea;
                int numLinea = 0;
                while ((linea = reader.readLine()) != null) {
                    numLinea++;
                    String limpia = linea.trim();
                    if (limpia.isEmpty() || limpia.startsWith("#")
                            || limpia.toLowerCase().startsWith("nombre")) {
                        continue;
                    }

                    String[] cols = limpia.split(",");
                    if (cols.length < 3) {
                        omitidas++;
                        detalleErrores.append("Línea ").append(numLinea)
                                .append(": columnas insuficientes.\n");
                        continue;
                    }

                    String nombre = cols[0].trim();
                    String correo = cols[1].trim();
                    String contrasena = cols[2].trim();
                    double saldo = 0.0;

                    String errNombre = ValidadorRegex.validarNombre(nombre);
                    String errCorreo = ValidadorRegex.validarCorreo(correo);
                    String errPass = ValidadorRegex.validarContrasena(contrasena);

                    if (errNombre != null || errCorreo != null || errPass != null) {
                        omitidas++;
                        detalleErrores.append("Línea ").append(numLinea)
                                .append(": formato inválido.\n");
                        continue;
                    }

                    if (cols.length >= 4 && !cols[3].trim().isEmpty()) {
                        String errMonto = ValidadorRegex.validarMonto(cols[3].trim());
                        if (errMonto != null) {
                            omitidas++;
                            detalleErrores.append("Línea ").append(numLinea)
                                    .append(": saldo inválido.\n");
                            continue;
                        }
                        saldo = Double.parseDouble(cols[3].trim());
                    }

                    if (BancoDatos.existeCorreo(correo)) {
                        omitidas++;
                        detalleErrores.append("Línea ").append(numLinea)
                                .append(": correo duplicado (").append(correo).append(").\n");
                        continue;
                    }

                    Cuenta nueva = new Cuenta(
                            nombre,
                            correo,
                            contrasena,
                            BancoDatos.generarNumeroCuentaUnico(),
                            BancoDatos.generarNipAleatorio(),
                            saldo
                    );
                    BancoDatos.agregarCuentaExistente(nueva);
                    importadas++;
                }
            }
        }

        String resumen = "Importación finalizada.\n"
                + "Cuentas importadas: " + importadas + "\n"
                + "Líneas omitidas: " + omitidas;
        if (detalleErrores.length() > 0) {
            resumen += "\n\nDetalle:\n" + detalleErrores;
        }
        return resumen;
    }

    private static String limpiarCsv(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace(",", " ").replaceAll("\\s+", " ").trim();
    }

    // ---------- 2. Flujos de bytes secuenciales (Respaldo y Restauración .bak) ----------

    /**
     * Crea un respaldo binario ({@code .bak}) empaquetando los bytes crudos de
     * {@code cuentas.dat} y {@code movimientos.dat} mediante
     * {@link FileInputStream} y {@link FileOutputStream}.
     *
     * @param destinoRespaldo ruta del archivo binario de respaldo
     * @throws IOException si ocurre un error de entrada/salida
     */
    public static void crearRespaldoBinario(Path destinoRespaldo) throws IOException {
        synchronized (BancoDatos.class) {
            File fCuentas = new File(BancoDatos.RUTA_CUENTAS);
            File fMovimientos = new File(BancoDatos.RUTA_MOVIMIENTOS);

            byte[] bytesCuentas = fCuentas.exists()
                    ? leerBytesArchivo(fCuentas)
                    : new byte[0];
            byte[] bytesMovimientos = fMovimientos.exists()
                    ? leerBytesArchivo(fMovimientos)
                    : new byte[0];

            try (FileOutputStream fos = new FileOutputStream(destinoRespaldo.toFile())) {
                // Firma de cabecera "PBK1" (4 bytes)
                fos.write(new byte[]{'P', 'B', 'K', '1'});
                escribirEntero(fos, bytesCuentas.length);
                fos.write(bytesCuentas);
                escribirEntero(fos, bytesMovimientos.length);
                fos.write(bytesMovimientos);
            }
        }
    }

    /**
     * Restaura {@code cuentas.dat} y {@code movimientos.dat} desde un archivo de
     * respaldo binario ({@code .bak}) utilizando {@link FileInputStream} y
     * {@link FileOutputStream}, y recarga los datos en memoria.
     *
     * @param archivoRespaldo ruta del archivo {@code .bak} a restaurar
     * @throws IOException si el archivo no tiene formato válido o falla la lectura
     */
    public static void restaurarRespaldoBinario(Path archivoRespaldo) throws IOException {
        synchronized (BancoDatos.class) {
            try (FileInputStream fis = new FileInputStream(archivoRespaldo.toFile())) {
                byte[] cabecera = new byte[4];
                if (fis.read(cabecera) != 4
                        || cabecera[0] != 'P' || cabecera[1] != 'B'
                        || cabecera[2] != 'K' || cabecera[3] != '1') {
                    throw new IOException("El archivo seleccionado no es un respaldo válido de Potro Bank.");
                }

                int lenCuentas = leerEntero(fis);
                if (lenCuentas < 0 || lenCuentas > 50_000_000) {
                    throw new IOException("Tamaño de bloque de cuentas corrupto.");
                }
                byte[] bytesCuentas = fis.readNBytes(lenCuentas);
                if (bytesCuentas.length != lenCuentas) {
                    throw new IOException("Respaldo incompleto en sección de cuentas.");
                }

                int lenMovimientos = leerEntero(fis);
                if (lenMovimientos < 0 || lenMovimientos > 50_000_000) {
                    throw new IOException("Tamaño de bloque de movimientos corrupto.");
                }
                byte[] bytesMovimientos = fis.readNBytes(lenMovimientos);
                if (bytesMovimientos.length != lenMovimientos) {
                    throw new IOException("Respaldo incompleto en sección de movimientos.");
                }

                try (FileOutputStream fosCuentas = new FileOutputStream(BancoDatos.RUTA_CUENTAS)) {
                    fosCuentas.write(bytesCuentas);
                }
                try (FileOutputStream fosMov = new FileOutputStream(BancoDatos.RUTA_MOVIMIENTOS)) {
                    fosMov.write(bytesMovimientos);
                }
            }

            BancoDatos.recargarDesdeArchivos();
        }
    }

    private static byte[] leerBytesArchivo(File archivo) throws IOException {
        byte[] datos = new byte[(int) archivo.length()];
        try (FileInputStream fis = new FileInputStream(archivo)) {
            int leidosTotal = 0;
            while (leidosTotal < datos.length) {
                int leidos = fis.read(datos, leidosTotal, datos.length - leidosTotal);
                if (leidos == -1) {
                    break;
                }
                leidosTotal += leidos;
            }
        }
        return datos;
    }

    private static void escribirEntero(FileOutputStream fos, int valor) throws IOException {
        fos.write((valor >>> 24) & 0xFF);
        fos.write((valor >>> 16) & 0xFF);
        fos.write((valor >>> 8) & 0xFF);
        fos.write(valor & 0xFF);
    }

    private static int leerEntero(FileInputStream fis) throws IOException {
        int b1 = fis.read();
        int b2 = fis.read();
        int b3 = fis.read();
        int b4 = fis.read();
        if ((b1 | b2 | b3 | b4) < 0) {
            throw new IOException("Fin de archivo inesperado al leer cabecera binaria.");
        }
        return (b1 << 24) | (b2 << 16) | (b3 << 8) | b4;
    }

    // ---------- 3. Administración de archivos (Mover y Borrar con NIO) ----------

    /**
     * Lista los nombres de los recibos {@code .txt} existentes dentro de la
     * carpeta {@code recibos}.
     *
     * @return lista con los nombres de archivo encontrados
     * @throws IOException si ocurre un error al explorar la carpeta
     */
    public static List<String> listarRecibos() throws IOException {
        List<String> nombres = new ArrayList<>();
        if (!Files.exists(CARPETA_RECIBOS)) {
            return nombres;
        }
        try (Stream<Path> flujo = Files.list(CARPETA_RECIBOS)) {
            flujo.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .forEach(nombres::add);
        }
        return nombres;
    }

    /**
     * Mueve un recibo desde la carpeta {@code recibos} hacia la subcarpeta
     * {@code recibos/archivados} utilizando {@link Files#move}.
     *
     * @param nombreRecibo nombre del archivo dentro de {@code recibos}
     * @return ruta final donde quedó archivado el recibo
     * @throws IOException si el archivo no existe o no puede moverse
     */
    public static Path archivarRecibo(String nombreRecibo) throws IOException {
        Path origen = CARPETA_RECIBOS.resolve(nombreRecibo);
        if (!Files.exists(origen)) {
            throw new IOException("El recibo no existe: " + nombreRecibo);
        }
        Files.createDirectories(CARPETA_ARCHIVADOS);
        Path destino = CARPETA_ARCHIVADOS.resolve(nombreRecibo);
        return Files.move(origen, destino, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Elimina un archivo de recibo dentro de {@code recibos} utilizando
     * {@link Files#deleteIfExists}.
     *
     * @param nombreRecibo nombre del archivo a borrar
     * @return {@code true} si el archivo existía y fue eliminado
     * @throws IOException si ocurre un error al eliminar el archivo
     */
    public static boolean eliminarRecibo(String nombreRecibo) throws IOException {
        Path objetivo = CARPETA_RECIBOS.resolve(nombreRecibo);
        return Files.deleteIfExists(objetivo);
    }
}