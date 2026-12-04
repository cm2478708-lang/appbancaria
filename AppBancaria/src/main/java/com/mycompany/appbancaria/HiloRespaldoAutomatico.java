/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.appbancaria;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * Hilo en segundo plano que hereda de {@link Thread} y realiza respaldos
 * binarios automáticos periódicos de los archivos de datos del banco,
 * sincronizándose sobre {@link BancoDatos} y controlando su ciclo de vida de
 * forma segura sin métodos obsoletos (Unidad III).
 *
 * @author Bilsox
 */
public class HiloRespaldoAutomatico extends Thread {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private volatile boolean ejecutando = true;
    private volatile boolean pausado = false;
    private final Object monitorPausa = new Object();

    private final long intervaloMs;
    private final Path rutaRespaldo;
    private final Consumer<String> onEstadoActualizado;

    /**
     * Construye el hilo de respaldo automático.
     *
     * @param intervaloSegundos   tiempo de espera entre respaldos en segundos
     * @param rutaRespaldo        ruta del archivo {@code .bak} de destino
     * @param onEstadoActualizado callback ejecutado en el hilo de Swing para mostrar el estado
     */
    public HiloRespaldoAutomatico(
            int intervaloSegundos,
            Path rutaRespaldo,
            Consumer<String> onEstadoActualizado) {
        super("Hilo-Respaldo-Automatico");
        this.intervaloMs = Math.max(5, intervaloSegundos) * 1000L;
        this.rutaRespaldo = rutaRespaldo;
        this.onEstadoActualizado = onEstadoActualizado;
        setDaemon(true);
    }

    @Override
    public void run() {
        notificarUI("Auto-respaldo: ACTIVO (cada " + (intervaloMs / 1000) + "s)");

        while (ejecutando && !isInterrupted()) {
            try {
                esperarSiEstaPausado();
                if (!ejecutando) {
                    break;
                }

                Thread.sleep(intervaloMs);

                esperarSiEstaPausado();
                if (!ejecutando) {
                    break;
                }

                // Acceso protegido al recurso compartido BancoDatos
                synchronized (BancoDatos.class) {
                    GestorArchivos.crearRespaldoBinario(rutaRespaldo);
                }

                String hora = LocalTime.now().format(FORMATO_HORA);
                notificarUI("Auto-respaldo OK (" + hora + ")");

            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (IOException ex) {
                notificarUI("Error en auto-respaldo: " + ex.getMessage());
            }
        }

        notificarUI("Auto-respaldo: DETENIDO");
    }

    private void esperarSiEstaPausado() throws InterruptedException {
        synchronized (monitorPausa) {
            while (pausado && ejecutando) {
                monitorPausa.wait();
            }
        }
    }

    /**
     * Pausa temporalmente la ejecución del hilo de respaldo.
     */
    public void pausar() {
        pausado = true;
        notificarUI("Auto-respaldo: PAUSADO");
    }

    /**
     * Reanuda el hilo si se encontraba pausado.
     */
    public void reanudar() {
        synchronized (monitorPausa) {
            pausado = false;
            monitorPausa.notifyAll();
        }
        notificarUI("Auto-respaldo: ACTIVO");
    }

    /**
     * Detiene el hilo de forma segura mediante bandera {@code volatile} e
     * interrupción limpia (sin utilizar {@code Thread.stop()}).
     */
    public void detenerSeguramente() {
        ejecutando = false;
        synchronized (monitorPausa) {
            pausado = false;
            monitorPausa.notifyAll();
        }
        interrupt();
    }

    /**
     * Indica si el hilo se encuentra pausado actualmente.
     *
     * @return {@code true} si está pausado
     */
    public boolean isPausado() {
        return pausado;
    }

    private void notificarUI(String mensaje) {
        if (onEstadoActualizado != null) {
            SwingUtilities.invokeLater(() -> onEstadoActualizado.accept(mensaje));
        }
    }
}