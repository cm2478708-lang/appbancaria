/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package com.mycompany.appbancaria;
import java.awt.Frame;
import java.util.List;
import javax.swing.JOptionPane;
/**
 *
 * @author Bilsox
 */
public class DialogoGestionCuenta extends javax.swing.JDialog {

    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(DialogoGestionCuenta.class.getName());

    private Runnable onDatosCambiados;

    public DialogoGestionCuenta(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        configurarLogica(parent);
    }

    public DialogoGestionCuenta(Frame parent, Runnable onDatosCambiados) {
        super(parent, "Gestión de Cuentas, Movimientos y Regex", true);
        this.onDatosCambiados = onDatosCambiados;
        initComponents();
        configurarLogica(parent);
    }

    private void configurarLogica(java.awt.Component parent) {
        setTitle("Gestión de Cuentas, Movimientos y Regex");
        setLocationRelativeTo(parent);

        btnEliminarMov.setText("Eliminar movimiento");
        btnBuscarRegex.setText("Buscar");
        btnReemplazarRegex.setText("Reemplazar");
        txtPatronRegex.setText("\\b(\\d{4})\\d{8}(\\d{4})\\b");
        txtReemplazoRegex.setText("$1********$2");

        txtResultadoRegex.setEditable(false);
        txtResultadoRegex.setLineWrap(true);
        txtResultadoRegex.setWrapStyleWord(true);

        cargarCombos();
    }

    private void cargarCombos() {
        cbxCuentas.removeAllItems();
        for (Cuenta c : BancoDatos.getCuentas()) {
            cbxCuentas.addItem(c.getNumeroCuenta() + " - " + c.getNombreCompleto());
        }
        mostrarDatosCuentaSeleccionada();

        cbxMovimientos.removeAllItems();
        List<Transferencia> movs = BancoDatos.getTransferencias();
        for (int i = 0; i < movs.size(); i++) {
            Transferencia t = movs.get(i);
            cbxMovimientos.addItem("#" + (i + 1) + " | " + t.getFecha()
                    + " | $" + String.format("%.2f", t.getMonto()) + " | " + t.getAsunto());
        }
        mostrarDatosMovimientoSeleccionado();
    }

    private String obtenerNumeroCuentaSeleccionado() {
        Object sel = cbxCuentas.getSelectedItem();
        if (sel == null) {
            return null;
        }
        String texto = sel.toString();
        int idx = texto.indexOf(" - ");
        return (idx > 0) ? texto.substring(0, idx).trim() : texto.trim();
    }

    private void mostrarDatosCuentaSeleccionada() {
        String num = obtenerNumeroCuentaSeleccionado();
        if (num == null) {
            txtNombre.setText("");
            txtCorreo.setText("");
            txtNip.setText("");
            txtSaldo.setText("");
            return;
        }
        Cuenta c = BancoDatos.buscarCuenta(num);
        if (c != null) {
            txtNombre.setText(c.getNombreCompleto());
            txtCorreo.setText(c.getCorreo());
            txtNip.setText(c.getNipCuenta());
            txtSaldo.setText(String.format("%.2f", c.getSaldo()));
        }
    }

    private void mostrarDatosMovimientoSeleccionado() {
        int idx = cbxMovimientos.getSelectedIndex();
        List<Transferencia> movs = BancoDatos.getTransferencias();
        if (idx >= 0 && idx < movs.size()) {
            txtNuevoAsunto.setText(movs.get(idx).getAsunto());
        } else {
            txtNuevoAsunto.setText("");
        }
    }

    private void guardarCambiosCuenta() {
        String num = obtenerNumeroCuentaSeleccionado();
        if (num == null) {
            return;
        }
        String nombre = txtNombre.getText().trim();
        String correo = txtCorreo.getText().trim();
        String nip = txtNip.getText().trim();
        String saldoTxt = txtSaldo.getText().trim();

        String errNombre = ValidadorRegex.validarNombre(nombre);
        String errCorreo = ValidadorRegex.validarCorreo(correo);
        String errNip = ValidadorRegex.validarNip(nip);
        String errMonto = ValidadorRegex.validarMonto(saldoTxt);

        if (errNombre != null || errCorreo != null || errNip != null || errMonto != null) {
            StringBuilder sb = new StringBuilder("Corrige los siguientes datos:\n");
            if (errNombre != null) sb.append(errNombre).append("\n");
            if (errCorreo != null) sb.append(errCorreo).append("\n");
            if (errNip != null) sb.append("- ").append(errNip).append("\n");
            if (errMonto != null) sb.append("- ").append(errMonto).append("\n");
            JOptionPane.showMessageDialog(this, sb.toString(), "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            double saldo = Double.parseDouble(saldoTxt);
            if (BancoDatos.modificarCuenta(num, nombre, correo, nip, saldo)) {
                JOptionPane.showMessageDialog(this, "Cuenta actualizada correctamente en cuentas.dat.");
                cargarCombos();
                notificarCambio();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarCuentaSeleccionada() {
        String num = obtenerNumeroCuentaSeleccionado();
        if (num == null) {
            return;
        }
        int resp = JOptionPane.showConfirmDialog(
                this,
                "¿Dar de baja la cuenta " + num + "?",
                "Confirmar baja",
                JOptionPane.YES_NO_OPTION
        );
        if (resp == JOptionPane.YES_OPTION) {
            try {
                if (BancoDatos.eliminarCuenta(num)) {
                    JOptionPane.showMessageDialog(this, "Cuenta dada de baja correctamente.");
                    cargarCombos();
                    notificarCambio();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void editarMovimientoSeleccionado() {
        int idx = cbxMovimientos.getSelectedIndex();
        String asunto = txtNuevoAsunto.getText().trim();
        if (idx < 0 || asunto.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona un movimiento y escribe un asunto válido.");
            return;
        }
        try {
            if (BancoDatos.modificarAsuntoMovimiento(idx, asunto)) {
                JOptionPane.showMessageDialog(this, "Movimiento actualizado en movimientos.dat.");
                cargarCombos();
                notificarCambio();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarMovimientoSeleccionado() {
        int idx = cbxMovimientos.getSelectedIndex();
        if (idx < 0) {
            return;
        }
        int resp = JOptionPane.showConfirmDialog(
                this,
                "¿Dar de baja el movimiento seleccionado?",
                "Confirmar baja",
                JOptionPane.YES_NO_OPTION
        );
        if (resp == JOptionPane.YES_OPTION) {
            try {
                if (BancoDatos.eliminarMovimiento(idx)) {
                    JOptionPane.showMessageDialog(this, "Movimiento dado de baja correctamente.");
                    cargarCombos();
                    notificarCambio();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String construirTextoResumen() {
        StringBuilder sb = new StringBuilder();
        for (Cuenta c : BancoDatos.getCuentas()) {
            sb.append("Cuenta: ").append(c.getNumeroCuenta())
              .append(" | Titular: ").append(c.getNombreCompleto())
              .append(" | Correo: ").append(c.getCorreo()).append("\n");
        }
        for (Transferencia t : BancoDatos.getTransferencias()) {
            sb.append("Mov ").append(t.getFecha())
              .append(": ").append(t.getEmisor()).append(" -> ").append(t.getDestino())
              .append(" | Asunto: ").append(t.getAsunto())
              .append(" | $").append(String.format("%.2f", t.getMonto())).append("\n");
        }
        return sb.toString();
    }

    private void ejecutarBusquedaRegex() {
        try {
            String base = construirTextoResumen();
            List<String> hallazgos = ValidadorRegex.buscarCoincidencias(base, txtPatronRegex.getText());
            txtResultadoRegex.setText("Coincidencias encontradas (" + hallazgos.size() + "):\n"
                    + String.join(", ", hallazgos));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Regex inválido", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ejecutarReemplazoRegex() {
        try {
            String base = construirTextoResumen();
            String transformado = ValidadorRegex.buscarYReemplazar(
                    base,
                    txtPatronRegex.getText(),
                    txtReemplazoRegex.getText()
            );
            txtResultadoRegex.setText(transformado);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Regex inválido", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void notificarCambio() {
        if (onDatosCambiados != null) {
            onDatosCambiados.run();
        }
    }
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        cbxCuentas = new javax.swing.JComboBox<>();
        jLabel2 = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        txtCorreo = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        txtNip = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtSaldo = new javax.swing.JTextField();
        btnGuardarCuenta = new javax.swing.JButton();
        btnEliminarCuenta = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        cbxMovimientos = new javax.swing.JComboBox<>();
        txtNuevoAsunto = new javax.swing.JTextField();
        btnEditarMov = new javax.swing.JButton();
        btnEliminarMov = new javax.swing.JButton();
        jPanel3 = new javax.swing.JPanel();
        jPanel4 = new javax.swing.JPanel();
        txtPatronRegex = new javax.swing.JTextField();
        txtReemplazoRegex = new javax.swing.JTextField();
        btnBuscarRegex = new javax.swing.JButton();
        btnReemplazarRegex = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        txtResultadoRegex = new javax.swing.JTextArea();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jPanel1.setLayout(new java.awt.GridLayout(0, 2));

        jLabel1.setText("Cuenta:");
        jPanel1.add(jLabel1);

        cbxCuentas.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        cbxCuentas.addActionListener(this::cbxCuentasActionPerformed);
        jPanel1.add(cbxCuentas);

        jLabel2.setText("Nombre:");
        jPanel1.add(jLabel2);

        txtNombre.setText("jTextField1");
        txtNombre.addActionListener(this::txtNombreActionPerformed);
        jPanel1.add(txtNombre);

        jLabel3.setText("Correo:");
        jPanel1.add(jLabel3);

        txtCorreo.setText("jTextField3");
        txtCorreo.addActionListener(this::txtCorreoActionPerformed);
        jPanel1.add(txtCorreo);

        jLabel5.setText("NIP:");
        jPanel1.add(jLabel5);

        txtNip.setText("jTextField4");
        txtNip.addActionListener(this::txtNipActionPerformed);
        jPanel1.add(txtNip);

        jLabel4.setText("Saldo:");
        jPanel1.add(jLabel4);

        txtSaldo.setText("jTextField2");
        jPanel1.add(txtSaldo);

        btnGuardarCuenta.setText("Guardar cambios");
        btnGuardarCuenta.addActionListener(this::btnGuardarCuentaActionPerformed);
        jPanel1.add(btnGuardarCuenta);

        btnEliminarCuenta.setText("Dar de baja cuenta");
        btnEliminarCuenta.addActionListener(this::btnEliminarCuentaActionPerformed);
        jPanel1.add(btnEliminarCuenta);

        cbxMovimientos.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        cbxMovimientos.addActionListener(this::cbxMovimientosActionPerformed);
        jPanel2.add(cbxMovimientos);

        txtNuevoAsunto.setColumns(15);
        jPanel2.add(txtNuevoAsunto);

        btnEditarMov.setText("Actualizar asunto");
        btnEditarMov.addActionListener(this::btnEditarMovActionPerformed);
        jPanel2.add(btnEditarMov);

        btnEliminarMov.setText("Eliminar movimient");
        btnEliminarMov.addActionListener(this::btnEliminarMovActionPerformed);
        jPanel2.add(btnEliminarMov);

        jPanel3.setLayout(new java.awt.BorderLayout());

        txtPatronRegex.setColumns(14);
        txtPatronRegex.setText("jTextField6");
        txtPatronRegex.addActionListener(this::txtPatronRegexActionPerformed);

        txtReemplazoRegex.setColumns(12);
        txtReemplazoRegex.setText("jTextField7");
        txtReemplazoRegex.addActionListener(this::txtReemplazoRegexActionPerformed);

        btnBuscarRegex.setText("jButton5");
        btnBuscarRegex.addActionListener(this::btnBuscarRegexActionPerformed);

        btnReemplazarRegex.setText("jButton6");
        btnReemplazarRegex.addActionListener(this::btnReemplazarRegexActionPerformed);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(323, 323, 323)
                .addComponent(txtPatronRegex, javax.swing.GroupLayout.PREFERRED_SIZE, 128, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtReemplazoRegex, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnBuscarRegex)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnReemplazarRegex)
                .addContainerGap(344, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(70, 70, 70)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtPatronRegex, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtReemplazoRegex, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnBuscarRegex)
                    .addComponent(btnReemplazarRegex))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jPanel3.add(jPanel4, java.awt.BorderLayout.PAGE_START);

        txtResultadoRegex.setColumns(20);
        txtResultadoRegex.setRows(5);
        jScrollPane2.setViewportView(txtResultadoRegex);

        jPanel3.add(jScrollPane2, java.awt.BorderLayout.CENTER);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel3, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, 238, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, 108, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, 269, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnGuardarCuentaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarCuentaActionPerformed
        guardarCambiosCuenta();
    }//GEN-LAST:event_btnGuardarCuentaActionPerformed

    private void cbxCuentasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbxCuentasActionPerformed
        mostrarDatosCuentaSeleccionada();
    }//GEN-LAST:event_cbxCuentasActionPerformed

    private void txtNombreActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtNombreActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtNombreActionPerformed

    private void txtCorreoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCorreoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtCorreoActionPerformed

    private void txtNipActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtNipActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtNipActionPerformed

    private void btnEliminarCuentaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarCuentaActionPerformed
        eliminarCuentaSeleccionada();
    }//GEN-LAST:event_btnEliminarCuentaActionPerformed

    private void btnEditarMovActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditarMovActionPerformed
        editarMovimientoSeleccionado();
    }//GEN-LAST:event_btnEditarMovActionPerformed

    private void btnEliminarMovActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarMovActionPerformed
        eliminarMovimientoSeleccionado();
    }//GEN-LAST:event_btnEliminarMovActionPerformed

    private void txtPatronRegexActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPatronRegexActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtPatronRegexActionPerformed

    private void txtReemplazoRegexActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtReemplazoRegexActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtReemplazoRegexActionPerformed

    private void btnBuscarRegexActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBuscarRegexActionPerformed
        ejecutarBusquedaRegex();
    }//GEN-LAST:event_btnBuscarRegexActionPerformed

    private void btnReemplazarRegexActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReemplazarRegexActionPerformed
        ejecutarReemplazoRegex();
    }//GEN-LAST:event_btnReemplazarRegexActionPerformed

    private void cbxMovimientosActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbxMovimientosActionPerformed
        mostrarDatosMovimientoSeleccionado();
    }//GEN-LAST:event_cbxMovimientosActionPerformed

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
                DialogoGestionCuenta dialog = new DialogoGestionCuenta(new javax.swing.JFrame(), true);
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
    private javax.swing.JButton btnBuscarRegex;
    private javax.swing.JButton btnEditarMov;
    private javax.swing.JButton btnEliminarCuenta;
    private javax.swing.JButton btnEliminarMov;
    private javax.swing.JButton btnGuardarCuenta;
    private javax.swing.JButton btnReemplazarRegex;
    private javax.swing.JComboBox<String> cbxCuentas;
    private javax.swing.JComboBox<String> cbxMovimientos;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTextField txtCorreo;
    private javax.swing.JTextField txtNip;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JTextField txtNuevoAsunto;
    private javax.swing.JTextField txtPatronRegex;
    private javax.swing.JTextField txtReemplazoRegex;
    private javax.swing.JTextArea txtResultadoRegex;
    private javax.swing.JTextField txtSaldo;
    // End of variables declaration//GEN-END:variables
}
