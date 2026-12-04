/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Clase encargada de generar y administrar comprobantes de transferencia en
 * formato de texto (.txt) utilizando flujos de caracteres secuenciales y NIO.
 */
public class GeneradorRecibos {

    private static final Path CARPETA_RECIBOS = Paths.get("recibos");
    private static final int ANCHO_LINEA = 42;

    /**
     * Genera un archivo de texto tipo ticket con los datos de una transferencia
     * dentro de la carpeta "recibos" del proyecto.
     *
     * @param emisor   cuenta que envía el dinero
     * @param receptor cuenta que recibe el dinero
     * @param monto    cantidad transferida
     * @param asunto   motivo o concepto de la transferencia
     * @return la ruta del archivo de recibo generado
     * @throws IOException si ocurre un error al crear la carpeta o escribir el archivo
     */
    public static Path generarRecibo(Cuenta emisor, Cuenta receptor, double monto, String asunto)
            throws IOException {

        Files.createDirectories(CARPETA_RECIBOS);

        LocalDateTime ahora = LocalDateTime.now();
        String fechaHora = ahora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        String marcaArchivo = ahora.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        String nombreArchivo = "recibo_" + marcaArchivo + ".txt";
        Path archivoRecibo = CARPETA_RECIBOS.resolve(nombreArchivo);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(archivoRecibo.toFile()))) {
            writer.write("==========================================");
            writer.newLine();
            writer.write("                POTRO BANK                ");
            writer.newLine();
            writer.write("       COMPROBANTE DE TRANSFERENCIA       ");
            writer.newLine();
            writer.write("==========================================");
            writer.newLine();
            escribirCampo(writer, "Fecha y hora:  ", fechaHora);
            writer.write("------------------------------------------");
            writer.newLine();
            writer.write("EMISOR");
            writer.newLine();
            escribirCampo(writer, "  Titular:     ", emisor.getNombreCompleto());
            escribirCampo(writer, "  No. Cuenta:  ", emisor.getNumeroCuenta());
            writer.write("------------------------------------------");
            writer.newLine();
            writer.write("RECEPTOR");
            writer.newLine();
            escribirCampo(writer, "  Titular:     ", receptor.getNombreCompleto());
            escribirCampo(writer, "  No. Cuenta:  ", receptor.getNumeroCuenta());
            writer.write("------------------------------------------");
            writer.newLine();
            writer.write("DETALLES DE LA OPERACION");
            writer.newLine();
            escribirCampo(writer, "  Asunto:      ", asunto);
            escribirCampo(writer, "  Monto:       ", "$" + String.format("%.2f", monto));
            writer.write("==========================================");
            writer.newLine();
            writer.write("       Gracias por usar Potro Bank        ");
            writer.newLine();
            writer.write("   Conserve este recibo para aclaraciones ");
            writer.newLine();
            writer.write("==========================================");
            writer.newLine();
        }

        return archivoRecibo;
    }

    /**
     * Escribe un campo con etiqueta y valor asegurando que ninguna línea
     * rebase el ancho máximo del ticket. Si el valor es largo, continúa en la
     * siguiente línea respetando la sangría.
     *
     * @param writer   flujo de escritura del archivo
     * @param etiqueta texto fijo del lado izquierdo
     * @param valor    dato dinámico a escribir
     * @throws IOException si ocurre un error al escribir en el archivo
     */
    private static void escribirCampo(BufferedWriter writer, String etiqueta, String valor)
            throws IOException {

        int maxValor = ANCHO_LINEA - etiqueta.length();
        String sangria = String.format("%" + etiqueta.length() + "s", "");
        String texto = (valor == null) ? "" : valor.replaceAll("\\s+", " ").trim();

        if (texto.isEmpty()) {
            writer.write(etiqueta);
            writer.newLine();
            return;
        }

        boolean primeraLinea = true;
        while (!texto.isEmpty()) {
            String linea;
            if (texto.length() <= maxValor) {
                linea = texto;
                texto = "";
            } else {
                int corte = texto.lastIndexOf(' ', maxValor);
                if (corte <= 0) {
                    corte = maxValor;
                }
                linea = texto.substring(0, corte).trim();
                texto = texto.substring(corte).trim();
            }

            writer.write((primeraLinea ? etiqueta : sangria) + linea);
            writer.newLine();
            primeraLinea = false;
        }
    }

    /**
     * Copia un recibo ya generado a otra ubicación elegida por el usuario.
     *
     * @param origen  ruta del recibo original en la carpeta del proyecto
     * @param destino ruta destino seleccionada por el usuario
     * @throws IOException si ocurre un error al copiar el archivo
     */
    public static void copiarRecibo(Path origen, Path destino) throws IOException {
        Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
    }
}