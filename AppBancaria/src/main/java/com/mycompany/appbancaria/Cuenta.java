package com.mycompany.appbancaria;

import java.time.LocalDate;

public class Cuenta {
    private String nombreCompleto;
    private String correo;
    private String contrasena;
    private String numeroCuenta;
    private String nipCuenta;
    private double saldo;

    public Cuenta(String nombreCompleto, String correo, String contrasena,
                  String numeroCuenta, String nipCuenta, double saldo) {
        this.nombreCompleto = nombreCompleto;
        this.correo = correo;
        this.contrasena = contrasena;
        this.numeroCuenta = numeroCuenta;
        this.nipCuenta = nipCuenta;
        this.saldo = saldo;
    }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getNumeroCuenta() { return numeroCuenta; }
    public String getNipCuenta() { return nipCuenta; }
    public void setNipCuenta(String nipCuenta) { this.nipCuenta = nipCuenta; }
    public double getSaldo() { return saldo; }
    public void setSaldo(double saldo) { this.saldo = saldo; }

    public void restarSaldo(double monto) { this.saldo -= monto; }
    public void sumarSaldo(double monto) { this.saldo += monto; }

    /** @return null si la transferencia se hizo; si no, el mensaje de error. */
    public String hacerTransferencia(String asunto, double monto, String noCuentaDestino) {
        synchronized (BancoDatos.class) {
            if (numeroCuenta.equals(noCuentaDestino)) {
                return "No puedes transferirte a tu propia cuenta.";
            }
            Cuenta destino = BancoDatos.buscarCuenta(noCuentaDestino);
            if (destino == null) {
                return "La cuenta destino no existe.";
            }
            if (monto < 1) {
                return "El monto mínimo es $1.00.";
            }
            if (monto > saldo) {
                return "Saldo insuficiente.";
            }

            restarSaldo(monto);
            destino.sumarSaldo(monto);

            Transferencia t = new Transferencia(numeroCuenta, noCuentaDestino, asunto,
                    monto, LocalDate.now(), saldo, destino.getSaldo());
            try {
                BancoDatos.registrarTransferencia(t);
            } catch (IllegalStateException ex) {
                // si falla el guardado, deshacemos
                sumarSaldo(monto);
                destino.restarSaldo(monto);
                return "No se pudo guardar la operación. Intenta de nuevo.";
            }
            return null;
        }
    }
}