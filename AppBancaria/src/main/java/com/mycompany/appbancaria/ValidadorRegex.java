package com.mycompany.appbancaria;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
/**
 * Clase de utilidad encargada de validar entradas de usuario y realizar
 * operaciones de búsqueda y reemplazo de texto mediante expresiones regulares
 * (Unidad IV).
 *
 * @author Bilsox
 */
public class ValidadorRegex {

    // Patrones precompilados con clases de caracteres, cuantificadores,
    // metacaracteres y grupos de captura
    private static final Pattern PATRON_SOLO_LETRAS =
            Pattern.compile("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$");
    private static final Pattern PATRON_NOMBRE =
            Pattern.compile("^[a-zA-ZáéíóúÁÉÍÓÚñÑ]+(\\s+[a-zA-ZáéíóúÁÉÍÓÚñÑ]+)+$");
    private static final Pattern PATRON_CORREO =
            Pattern.compile("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,6}$");
    private static final Pattern PATRON_CUENTA =
            Pattern.compile("^\\d{16}$");
    private static final Pattern PATRON_NIP =
            Pattern.compile("^\\d{4}$");
    private static final Pattern PATRON_MONTO =
            Pattern.compile("^\\d{1,9}(\\.\\d{1,2})?$");

    private static final Pattern PATRON_MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern PATRON_MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern PATRON_DIGITO = Pattern.compile("\\d");
    private static final Pattern PATRON_ENMASCARAR_CUENTA =
            Pattern.compile("^(\\d{4})\\d{8}(\\d{4})$");

    /**
     * Valida que el nombre completo contenga únicamente letras y espacios, y
     * cuente con al menos un nombre y un apellido.
     *
     * @param nombre cadena con el nombre completo a validar
     * @return {@code null} si el nombre es válido, o un mensaje descriptivo del error
     */
    public static String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "- El nombre completo no puede estar vacío.";
        }
        String limpio = normalizarEspacios(nombre);

        Matcher matcherLetras = PATRON_SOLO_LETRAS.matcher(limpio);
        if (!matcherLetras.matches()) {
            return "- El nombre solo debe contener letras y espacios (sin números ni símbolos).";
        }

        Matcher matcherNombre = PATRON_NOMBRE.matcher(limpio);
        if (!matcherNombre.matches()) {
            return "- Ingresa al menos un nombre y un apellido.";
        }
        return null;
    }

    /**
     * Valida que el correo electrónico tenga una estructura válida
     * (usuario@dominio.ext).
     *
     * @param correo dirección de correo electrónico a validar
     * @return {@code null} si el correo es válido, o un mensaje descriptivo del error
     */
    public static String validarCorreo(String correo) {
        if (correo == null || correo.trim().isEmpty()) {
            return "- El correo electrónico no puede estar vacío.";
        }
        Matcher matcher = PATRON_CORREO.matcher(correo.trim());
        if (!matcher.matches()) {
            return "- El correo no tiene un formato válido (ejemplo: usuario@dominio.com).";
        }
        return null;
    }

    /**
     * Valida que la contraseña tenga al menos 8 caracteres, una mayúscula, una
     * minúscula y un dígito numérico.
     *
     * @param contrasena contraseña a evaluar
     * @return {@code null} si cumple todos los requisitos, o el detalle de lo que falta
     */
    public static String validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return "- La contraseña no puede estar vacía.";
        }

        List<String> faltantes = new ArrayList<>();

        if (contrasena.length() < 8) {
            faltantes.add("mínimo 8 caracteres");
        }
        if (!PATRON_MAYUSCULA.matcher(contrasena).find()) {
            faltantes.add("al menos una letra mayúscula");
        }
        if (!PATRON_MINUSCULA.matcher(contrasena).find()) {
            faltantes.add("al menos una letra minúscula");
        }
        if (!PATRON_DIGITO.matcher(contrasena).find()) {
            faltantes.add("al menos un número");
        }

        if (faltantes.isEmpty()) {
            return null;
        }

        return "- A tu contraseña le falta: " + String.join(", ", faltantes) + ".";
    }

    /**
     * Valida que el número de cuenta tenga exactamente 16 dígitos numéricos.
     *
     * @param cuenta número de cuenta bancaria
     * @return {@code null} si es válido, o un mensaje descriptivo del error
     */
    public static String validarNumeroCuenta(String cuenta) {
        if (cuenta == null || cuenta.trim().isEmpty()) {
            return "El número de cuenta no puede estar vacío.";
        }
        Matcher matcher = PATRON_CUENTA.matcher(cuenta.trim());
        if (!matcher.matches()) {
            return "El número de cuenta debe tener exactamente 16 dígitos (solo números).";
        }
        return null;
    }

    /**
     * Valida que el NIP esté compuesto por exactamente 4 dígitos numéricos.
     *
     * @param nip clave NIP a validar
     * @return {@code null} si es válido, o un mensaje descriptivo del error
     */
    public static String validarNip(String nip) {
        if (nip == null || nip.isEmpty()) {
            return "El NIP no puede estar vacío.";
        }
        Matcher matcher = PATRON_NIP.matcher(nip);
        if (!matcher.matches()) {
            return "El NIP debe tener exactamente 4 dígitos (solo números).";
        }
        return null;
    }

    /**
     * Valida que el monto sea un número positivo con hasta 9 enteros y máximo
     * 2 decimales opcionales.
     *
     * @param monto cadena que representa el monto monetario
     * @return {@code null} si el formato es válido, o un mensaje descriptivo del error
     */
    public static String validarMonto(String monto) {
        if (monto == null || monto.trim().isEmpty()) {
            return "El monto no puede estar vacío.";
        }
        Matcher matcher = PATRON_MONTO.matcher(monto.trim());
        if (!matcher.matches()) {
            return "El monto debe ser un número positivo con máximo 2 decimales.";
        }
        return null;
    }

    /**
     * Busca todas las coincidencias de una expresión regular dentro de un texto
     * utilizando {@link Pattern}, {@link Matcher} y {@link MatchResult}.
     *
     * @param texto       texto sobre el cual se realizará la búsqueda
     * @param patronRegex expresión regular a buscar
     * @return lista con cada fragmento encontrado que coincidió con el patrón
     * @throws IllegalArgumentException si la expresión regular tiene sintaxis inválida
     */
    public static List<String> buscarCoincidencias(String texto, String patronRegex) {
        List<String> resultados = new ArrayList<>();
        if (texto == null || patronRegex == null || patronRegex.isEmpty()) {
            return resultados;
        }
        try {
            Pattern patron = Pattern.compile(patronRegex, Pattern.CASE_INSENSITIVE);
            Matcher matcher = patron.matcher(texto);
            while (matcher.find()) {
                MatchResult matchResult = matcher.toMatchResult();
                resultados.add(matchResult.group());
            }
        } catch (PatternSyntaxException ex) {
            throw new IllegalArgumentException(
                    "La expresión regular no es válida: " + ex.getDescription(), ex);
        }
        return resultados;
    }

    /**
     * Reemplaza todas las coincidencias de una expresión regular dentro de un
     * texto, admitiendo referencias a grupos de captura (como {@code $1}, {@code $2}).
     *
     * @param texto       texto original
     * @param patronRegex expresión regular a localizar
     * @param reemplazo   cadena de reemplazo (puede incluir referencias a grupos)
     * @return el texto resultante tras aplicar los reemplazos
     * @throws IllegalArgumentException si la expresión regular tiene sintaxis inválida
     */
    public static String buscarYReemplazar(String texto, String patronRegex, String reemplazo) {
        if (texto == null) {
            return "";
        }
        if (patronRegex == null || patronRegex.isEmpty()) {
            return texto;
        }
        try {
            Pattern patron = Pattern.compile(patronRegex, Pattern.CASE_INSENSITIVE);
            Matcher matcher = patron.matcher(texto);
            return matcher.replaceAll(reemplazo == null ? "" : reemplazo);
        } catch (PatternSyntaxException ex) {
            throw new IllegalArgumentException(
                    "Expresión regular o reemplazo inválido: " + ex.getDescription(), ex);
        }
    }

    /**
     * Enmascara los 8 dígitos centrales de una cuenta de 16 dígitos utilizando
     * grupos de captura y referencias ({@code $1********$2}).
     *
     * @param numeroCuenta número de cuenta de 16 dígitos
     * @return cuenta enmascarada (ejemplo: {@code 4000********9012}), o el valor original si no aplica
     */
    public static String enmascararCuenta(String numeroCuenta) {
        if (numeroCuenta == null) {
            return "";
        }
        Matcher matcher = PATRON_ENMASCARAR_CUENTA.matcher(numeroCuenta.trim());
        return matcher.replaceFirst("$1********$2");
    }

    /**
     * Elimina espacios duplicados y recortes extremos usando {@link String#replaceAll(String, String)}.
     *
     * @param texto texto a limpiar
     * @return texto con espacios simples normalizados
     */
    public static String normalizarEspacios(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().replaceAll("\\s+", " ");
    }
}