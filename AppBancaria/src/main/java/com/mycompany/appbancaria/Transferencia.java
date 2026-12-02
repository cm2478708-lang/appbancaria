/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;

import java.time.LocalDate;

/**
 *
 * @author yisus
 */
public class Transferencia {
    Cuenta emisor;
    String asunto;
    double monto;
    LocalDate fecha;
    String destino;
    double saldoRestante;

    public Transferencia(Cuenta emisor,String asunto, double monto, LocalDate fecha, String noCuentaDestino,double saldoRestante) {
        this.emisor = emisor;
        this.asunto = asunto;
        this.monto = monto;
        this.fecha = fecha;
        this.destino = noCuentaDestino;
        this.saldoRestante = saldoRestante;
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String asunto) {
        this.asunto = asunto;
    }

    public double getMonto() {
        return monto;
    }

    public void setMonto(double monto) {
        this.monto = monto;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public double getSaldoRestante() {
        return saldoRestante;
    }

    public void setSaldoRestante(double saldoRestante) {
        this.saldoRestante = saldoRestante;
    }
    
}
