package com.mycompany.appbancaria;

/**
 *
 * @author Bilsox
 */

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ValidadorRegex {

    
    private static final String REGEX_NOMBRE = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ]+(\\s+[a-zA-ZáéíóúÁÉÍÓÚñÑ]+)+$";
    
    
    private static final String REGEX_CORREO = "^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,6}$";

    
    public static String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "- El nombre completo no puede estar vacío.";
        }
        String limpio = nombre.trim();
        if (!Pattern.matches("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$", limpio)) {
            return "- El nombre solo debe contener letras y espacios (sin números ni símbolos).";
        }
        if (!Pattern.matches(REGEX_NOMBRE, limpio)) {
            return "- Ingresa al menos un nombre y un apellido.";
        }
        return null;
    }

    
    public static String validarCorreo(String correo) {
        if (correo == null || correo.trim().isEmpty()) {
            return "- El correo electrónico no puede estar vacío.";
        }
        if (!Pattern.matches(REGEX_CORREO, correo.trim())) {
            return "- El correo no tiene un formato válido (ejemplo: usuario@dominio.com).";
        }
        return null;
    }

    
    public static String validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return "- La contraseña no puede estar vacía.";
        }

        List<String> faltantes = new ArrayList<>();

        if (contrasena.length() < 8) {
            faltantes.add("mínimo 8 caracteres");
        }
        if (!Pattern.compile("[A-Z]").matcher(contrasena).find()) {
            faltantes.add("al menos una letra mayúscula");
        }
        if (!Pattern.compile("[a-z]").matcher(contrasena).find()) {
            faltantes.add("al menos una letra minúscula");
        }
        if (!Pattern.compile("\\d").matcher(contrasena).find()) {
            faltantes.add("al menos un número");
        }

        if (faltantes.isEmpty()) {
            return null;
        }

        return "- A tu contraseña le falta: " + String.join(", ", faltantes) + ".";
    }
}
