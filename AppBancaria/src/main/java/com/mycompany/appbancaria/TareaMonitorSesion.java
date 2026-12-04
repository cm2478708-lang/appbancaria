/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.BiConsumer;
import javax.swing.SwingUtilities;

/**
 * Tarea ejecutable ({@link Runnable}) que actualiza en segundo plano el reloj
 * del sistema, el contador de tiempo de sesión activa y el porcentaje de ciclo
 * para la barra de progreso de la interfaz gráfica sin bloquear el hilo de Swing
 * (Unidad III).
 *
 * @author Bilsox
 */
public class TareaMonitorSesion implements Runnable {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private volatile boolean ejecutando = true;
    private volatile boolean pausado = false;
    private final Object monitorPausa = new Object();

    private int segundosTranscurridos = 0;
    private final BiConsumer<String, Integer> onActualizacion;

    /**
     * Construye la tarea de monitoreo de sesión.
     *
     * @param onActualizacion callback que recibe el texto formateado de hora/sesión
     *                        y el valor de progreso (0-100) dentro del hilo de Swing
     */
    public TareaMonitorSesion(BiConsumer<String, Integer> onActualizacion) {
        this.onActualizacion = onActualizacion;
    }

    @Override
    public void run() {
        while (ejecutando && !Thread.currentThread().isInterrupted()) {
            try {
                synchronized (monitorPausa) {
                    while (pausado && ejecutando) {
                        monitorPausa.wait();
                    }
                }
                if (!ejecutando) {
                    break;
                }

                String horaActual = LocalTime.now().format(FORMATO_HORA);
                String duracion = formatearDuracion(segundosTranscurridos);
                String texto = "Hora: " + horaActual + "  |  Sesión activa: " + duracion;
                int progresoCiclo = ((segundosTranscurridos % 30) * 100) / 30;

                if (onActualizacion != null) {
                    SwingUtilities.invokeLater(() -> onActualizacion.accept(texto, progresoCiclo));
                }

                Thread.sleep(1000L);
                segundosTranscurridos++;

            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private String formatearDuracion(int totalSegundos) {
        int horas = totalSegundos / 3600;
        int minutos = (totalSegundos % 3600) / 60;
        int segundos = totalSegundos % 60;
        return String.format("%02d:%02d:%02d", horas, minutos, segundos);
    }

    /**
     * Pausa temporalmente el conteo del monitor de sesión.
     */
    public void pausar() {
        pausado = true;
    }

    /**
     * Reanuda el conteo del monitor de sesión.
     */
    public void reanudar() {
        synchronized (monitorPausa) {
            pausado = false;
            monitorPausa.notifyAll();
        }
    }

    /**
     * Finaliza la tarea de forma segura liberando cualquier espera e
     * interrumpiendo el hilo asociado.
     *
     * @param hiloAsociado instancia de {@link Thread} que ejecuta esta tarea
     */
    public void detenerSeguramente(Thread hiloAsociado) {
        ejecutando = false;
        synchronized (monitorPausa) {
            pausado = false;
            monitorPausa.notifyAll();
        }
        if (hiloAsociado != null) {
            hiloAsociado.interrupt();
        }
    }

    /**
     * Indica si el monitor se encuentra pausado.
     *
     * @return {@code true} si está pausado
     */
    public boolean isPausado() {
        return pausado;
    }
}