package com.mycompany.appbancaria;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
    private final List<Transferencia> transferencias = new ArrayList<>();
    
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
    
    public void restarSaldo(double monto){
        this.saldo -= monto;
    }
    
    public void sumarSaldo(double monto){
        this.saldo += monto;
    }
    
    public boolean hacerTransferencia(Cuenta emisor,String asunto, double monto,String noCuentaDestino){
        if (emisor.getNumeroCuenta().equals(noCuentaDestino)){
            return false;
        }
        for(Cuenta c : BancoDatos.getCuentas()){
            if(c.getNumeroCuenta().equals(noCuentaDestino)){
                if(emisor.getSaldo() < monto || monto < 1){
                    return false;
                }
                else {
                    emisor.restarSaldo(monto);
                    c.sumarSaldo(monto);
                    Transferencia transferecia = new Transferencia(emisor,asunto,monto,LocalDate.now(),noCuentaDestino,emisor.getSaldo());
                    transferencias.add(transferecia);
                    BancoDatos.agregarTransferencia(transferecia);
                    BancoDatos.guardarDatos();
                    return true;
                }
            }
        }
        return false;
    }
}
