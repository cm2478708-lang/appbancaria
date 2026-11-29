package com.mycompany.appbancaria;

/**
 *
 * @author Bilsox
 */

public class Cuenta {
    private String nombreCompleto;
    private String correo;
    private String contrasena;
    private String numeroCuenta;
    private String nipCuenta;
    private double saldo;

    public Cuenta(String nombreCompleto, String correo, String contrasena, String numeroCuenta, String nipCuenta, double saldo) {
        this.nombreCompleto = nombreCompleto;
        this.correo = correo;
        this.contrasena = contrasena;
        this.numeroCuenta = numeroCuenta;
        this.nipCuenta = nipCuenta;
        this.saldo = saldo;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public String getNipCuenta() {
        return nipCuenta;
    }

    public void setNipCuenta(String nipCuenta) {
        this.nipCuenta = nipCuenta;
    }

    public double getSaldo() {
        return saldo;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }
}