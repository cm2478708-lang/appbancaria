/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;

import java.time.LocalDate;

public class Transferencia {
    private final String emisor;        
    private final String destino;       
    private final String asunto;
    private final double monto;
    private final LocalDate fecha;
    private final double saldoRestante; 
    private final double saldoDestino;  
    public Transferencia(String emisor, String destino, String asunto, double monto,
                         LocalDate fecha, double saldoRestante, double saldoDestino) {
        this.emisor = emisor;
        this.destino = destino;
        this.asunto = asunto;
        this.monto = monto;
        this.fecha = fecha;
        this.saldoRestante = saldoRestante;
        this.saldoDestino = saldoDestino;
    }

    public String getEmisor() { return emisor; }
    public String getDestino() { return destino; }
    public String getAsunto() { return asunto; }
    public double getMonto() { return monto; }
    public LocalDate getFecha() { return fecha; }
    public double getSaldoRestante() { return saldoRestante; }
    public double getSaldoDestino() { return saldoDestino; }
}