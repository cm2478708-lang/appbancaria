/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package com.mycompany.appbancaria;
import java.awt.Component;
import java.awt.Frame;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
/**
 *
 * @author Bilsox
 */
public class DialogoArchivosRespaldo extends javax.swing.JDialog {

    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(DialogoArchivosRespaldo.class.getName());

    private Runnable onDatosCambiados;

    public DialogoArchivosRespaldo(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        configurarLogica(parent);
    }

    public DialogoArchivosRespaldo(Frame parent, Runnable onDatosCambiados) {
        super(parent, "Exportación CSV, Respaldos .BAK y Recibos", true);
        this.onDatosCambiados = onDatosCambiados;
        initComponents();
        configurarLogica(parent);
    }

    private void configurarLogica(Component parent) {
        setTitle("Exportación CSV, Respaldos .BAK y Recibos");
        setLocationRelativeTo(parent);

        txtBitacora.setEditable(false);
        txtBitacora.setLineWrap(true);
        txtBitacora.setWrapStyleWord(true);

        cargarRecibos();
        registrarBitacora("Panel de archivos y respaldos listo.");
    }

    private void cargarRecibos() {
        cbxRecibos.removeAllItems();
        try {
            List<String> recibos = GestorArchivos.listarRecibos();
            for (String nombre : recibos) {
                cbxRecibos.addItem(nombre);
            }
            if (recibos.isEmpty()) {
                registrarBitacora("No hay recibos pendientes en la carpeta /recibos.");
            }
        } catch (Exception ex) {
            registrarBitacora("Error al listar recibos: " + ex.getMessage());
        }
    }

    private void registrarBitacora(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        txtBitacora.append("[" + hora + "] " + mensaje + "\n");
    }

    private void accionExportarCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar reporte CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));
        chooser.setSelectedFile(new File("reporte_potrobank.csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            if (!archivo.getName().toLowerCase().endsWith(".csv")) {
                archivo = new File(archivo.getAbsolutePath() + ".csv");
            }
            try {
                GestorArchivos.exportarReporteCSV(archivo.toPath());
                registrarBitacora("Reporte CSV exportado: " + archivo.getName());
                JOptionPane.showMessageDialog(this, "CSV exportado correctamente en:\n" + archivo.getAbsolutePath());
            } catch (Exception ex) {
                registrarBitacora("Error exportando CSV: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionImportarCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar archivo CSV de cuentas");
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            try {
                String resumen = GestorArchivos.importarCuentasCSV(archivo.toPath());
                registrarBitacora("Importación CSV completada desde " + archivo.getName());
                JOptionPane.showMessageDialog(this, resumen, "Resultado de importación", JOptionPane.INFORMATION_MESSAGE);
                notificarCambio();
            } catch (Exception ex) {
                registrarBitacora("Error importando CSV: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionRespaldarBak() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar respaldo binario (.bak)");
        chooser.setFileFilter(new FileNameExtensionFilter("Respaldo binario (*.bak)", "bak"));
        chooser.setSelectedFile(new File("respaldo_potrobank.bak"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            if (!archivo.getName().toLowerCase().endsWith(".bak")) {
                archivo = new File(archivo.getAbsolutePath() + ".bak");
            }
            try {
                GestorArchivos.crearRespaldoBinario(archivo.toPath());
                registrarBitacora("Respaldo binario creado: " + archivo.getName());
                JOptionPane.showMessageDialog(this, "Respaldo .BAK guardado en:\n" + archivo.getAbsolutePath());
            } catch (Exception ex) {
                registrarBitacora("Error creando respaldo: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionRestaurarBak() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar respaldo binario (.bak)");
        chooser.setFileFilter(new FileNameExtensionFilter("Respaldo binario (*.bak)", "bak"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            int resp = JOptionPane.showConfirmDialog(
                    this,
                    "¿Restaurar los datos desde " + archivo.getName() + "?\nSe reemplazarán las cuentas y movimientos actuales.",
                    "Confirmar restauración",
                    JOptionPane.YES_NO_OPTION
            );
            if (resp == JOptionPane.YES_OPTION) {
                try {
                    GestorArchivos.restaurarRespaldoBinario(archivo.toPath());
                    registrarBitacora("Datos restaurados desde: " + archivo.getName());
                    JOptionPane.showMessageDialog(this, "Respaldo restaurado correctamente.");
                    notificarCambio();
                } catch (Exception ex) {
                    registrarBitacora("Error restaurando respaldo: " + ex.getMessage());
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void accionArchivarRecibo() {
        Object sel = cbxRecibos.getSelectedItem();
        if (sel == null) {
            JOptionPane.showMessageDialog(this, "No hay ningún recibo seleccionado.");
            return;
        }
        String nombre = sel.toString();
        try {
            Path destino = GestorArchivos.archivarRecibo(nombre);
            registrarBitacora("Recibo movido a: " + destino);
            JOptionPane.showMessageDialog(this, "Recibo archivado en:\n" + destino);
            cargarRecibos();
        } catch (Exception ex) {
            registrarBitacora("Error al archivar: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void accionEliminarRecibo() {
        Object sel = cbxRecibos.getSelectedItem();
        if (sel == null) {
            JOptionPane.showMessageDialog(this, "No hay ningún recibo seleccionado.");
            return;
        }
        String nombre = sel.toString();
        int resp = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar permanentemente el recibo " + nombre + "?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION
        );
        if (resp == JOptionPane.YES_OPTION) {
            try {
                if (GestorArchivos.eliminarRecibo(nombre)) {
                    registrarBitacora("Recibo eliminado: " + nombre);
                    JOptionPane.showMessageDialog(this, "Recibo eliminado correctamente.");
                    cargarRecibos();
                }
            } catch (Exception ex) {
                registrarBitacora("Error al eliminar: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void notificarCambio() {
        if (onDatosCambiados != null) {
            onDatosCambiados.run();
        }
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        btnExportarCsv = new javax.swing.JButton();
        btnImportarCsv = new javax.swing.JButton();
        btnRespaldarBak = new javax.swing.JButton();
        btnRestaurarBak = new javax.swing.JButton();
        cbxRecibos = new javax.swing.JComboBox<>();
        btnArchivar = new javax.swing.JButton();
        btnEliminar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        txtBitacora = new javax.swing.JTextArea();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        btnExportarCsv.setText("Exportar CSV");
        btnExportarCsv.addActionListener(this::btnExportarCsvActionPerformed);

        btnImportarCsv.setText("Importar CSV");
        btnImportarCsv.addActionListener(this::btnImportarCsvActionPerformed);

        btnRespaldarBak.setText("Crear respaldo .BAK");
        btnRespaldarBak.addActionListener(this::btnRespaldarBakActionPerformed);

        btnRestaurarBak.setText("Restaurar .BAK");
        btnRestaurarBak.addActionListener(this::btnRestaurarBakActionPerformed);

        cbxRecibos.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        cbxRecibos.addActionListener(this::cbxRecibosActionPerformed);

        btnArchivar.setText("Mover recibo a /archivados");
        btnArchivar.addActionListener(this::btnArchivarActionPerformed);

        btnEliminar.setText("Eliminar recibo");
        btnEliminar.addActionListener(this::btnEliminarActionPerformed);

        txtBitacora.setColumns(20);
        txtBitacora.setRows(5);
        jScrollPane1.setViewportView(txtBitacora);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(cbxRecibos, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(114, 114, 114))
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(51, 51, 51)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(btnRespaldarBak, javax.swing.GroupLayout.PREFERRED_SIZE, 1, Short.MAX_VALUE)
                            .addComponent(btnExportarCsv, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(btnRestaurarBak)
                            .addComponent(btnImportarCsv)))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 291, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnArchivar)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnEliminar)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnExportarCsv)
                    .addComponent(btnImportarCsv))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnRestaurarBak)
                    .addComponent(btnRespaldarBak))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(cbxRecibos, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnArchivar)
                    .addComponent(btnEliminar))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 119, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnArchivarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnArchivarActionPerformed
        accionArchivarRecibo();
    }//GEN-LAST:event_btnArchivarActionPerformed

    private void btnExportarCsvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportarCsvActionPerformed
        accionExportarCsv();
    }//GEN-LAST:event_btnExportarCsvActionPerformed

    private void btnImportarCsvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImportarCsvActionPerformed
        accionImportarCsv();
    }//GEN-LAST:event_btnImportarCsvActionPerformed

    private void btnRespaldarBakActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRespaldarBakActionPerformed
        accionRespaldarBak();
    }//GEN-LAST:event_btnRespaldarBakActionPerformed

    private void btnRestaurarBakActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRestaurarBakActionPerformed
        accionRestaurarBak();
    }//GEN-LAST:event_btnRestaurarBakActionPerformed

    private void cbxRecibosActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbxRecibosActionPerformed
        Object sel = cbxRecibos.getSelectedItem();
        if (sel != null) {
            registrarBitacora("Seleccionado: " + sel);
        }
    }//GEN-LAST:event_cbxRecibosActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        accionEliminarRecibo();
    }//GEN-LAST:event_btnEliminarActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(new Runnable() {
            @Override
            public void run() {
                DialogoArchivosRespaldo dialog = new DialogoArchivosRespaldo(new javax.swing.JFrame(), true);
                dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        System.exit(0);
                    }
                });
                dialog.setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnArchivar;
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnExportarCsv;
    private javax.swing.JButton btnImportarCsv;
    private javax.swing.JButton btnRespaldarBak;
    private javax.swing.JButton btnRestaurarBak;
    private javax.swing.JComboBox<String> cbxRecibos;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea txtBitacora;
    // End of variables declaration//GEN-END:variables
}
