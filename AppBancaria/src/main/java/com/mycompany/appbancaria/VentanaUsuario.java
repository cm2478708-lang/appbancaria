/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package com.mycompany.appbancaria;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Paths;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
/**
 *
 * @author cm247
 */
public class VentanaUsuario extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(VentanaUsuario.class.getName());
    Cuenta c;
    private HiloRespaldoAutomatico hiloRespaldo;
    private TareaMonitorSesion tareaMonitor;
    private Thread hiloMonitor;
    /**
     * Creates new form VentanaUsuario
     */
    private void cargarMovimientos() {
        DefaultTableModel m = (DefaultTableModel) tblMovimientos.getModel();
        m.setRowCount(0);

        String filtroTipo = (cbxFiltroMov.getSelectedItem() != null)
                ? cbxFiltroMov.getSelectedItem().toString()
                : "Todos";
        String textoBusqueda = txtBuscarMov.getText().trim().toLowerCase();

        List<Transferencia> lista = BancoDatos.getMovimientosDe(c.getNumeroCuenta());

        for (int i = lista.size() - 1; i >= 0; i--) {
            Transferencia t = lista.get(i);
            boolean enviada = t.getEmisor().equals(c.getNumeroCuenta());

            if ("Enviados".equals(filtroTipo) && !enviada) {
                continue;
            }
            if ("Recibidos".equals(filtroTipo) && enviada) {
                continue;
            }

            String asuntoCol = enviada ? t.getAsunto() : t.getAsunto() + " (recibido)";
            String montoCol = (enviada ? "-" : "+") + String.format("%.2f", t.getMonto());
            String fechaCol = t.getFecha().toString();
            String cuentaCol = enviada ? t.getDestino() : "De: " + t.getEmisor();
            String saldoCol = String.format("%.2f",
                    enviada ? t.getSaldoRestante() : t.getSaldoDestino());

            if (!textoBusqueda.isEmpty()) {
                String filaCompleta = (asuntoCol + " " + montoCol + " "
                        + fechaCol + " " + cuentaCol).toLowerCase();
                if (!filaCompleta.contains(textoBusqueda)) {
                    continue;
                }
            }

            m.addRow(new Object[]{asuntoCol, montoCol, fechaCol, cuentaCol, saldoCol});
        }
    }
    
    public VentanaUsuario(Cuenta c) {
        this.c = c;
        initComponents();
        setLocationRelativeTo(null);
        // Textos del menú superior
        jMenu1.setText("Archivo");
        jMenuItem1.setText("Exportar / Importar CSV y Respaldos...");
        jMenuItem2.setText("Cerrar sesión");
        jMenuItem3.setText("Gestionar Cuentas, Movimientos y Regex...");
        jMenuItem4.setText("Panel Admin");
        
        // Cargar datos del usuario
        lblNombre.setText(c.getNombreCompleto());
        lblNoCuentaValor.setText(c.getNumeroCuenta());
        txtClave.setText(c.getNipCuenta());
        lblSaldoValor.setText(String.format("%.2f", c.getSaldo()));
        cargarMovimientos();
        
        // Mostrar u ocultar NIP
        cbxVerClave.addActionListener(e -> {
            if (cbxVerClave.isSelected()) {
                txtClave.setEchoChar((char) 0);
            } else {
                txtClave.setEchoChar('\u2022');
            }
        });

        // KeyListener: filtra la tabla mientras escribes en el buscador
        txtBuscarMov.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent evt) {
                cargarMovimientos();
            }
        });

        // Clics en las opciones del menú
        jMenuItem1.addActionListener(e -> abrirDialogoArchivos());
        jMenuItem2.addActionListener(e -> btnAtrasActionPerformed(null));
        jMenuItem3.addActionListener(e -> abrirDialogoGestion());
        jMenuItem4.addActionListener(e -> abrirPanelAdmin());
        // Detener hilos si cierran la ventana con la X
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                detenerHilos();
            }
        });

        iniciarHilosSegundoPlano();
    }

    private void iniciarHilosSegundoPlano() {
        hiloRespaldo = new HiloRespaldoAutomatico(
                30,
                Paths.get("respaldo_auto.bak"),
                estado -> lblEstadoRespaldo.setText(estado)
        );
        hiloRespaldo.start();

        tareaMonitor = new TareaMonitorSesion((texto, progreso) -> {
            lblRelojSesion.setText(texto);
            pgbRespaldo.setValue(progreso);
        });
        hiloMonitor = new Thread(tareaMonitor, "Hilo-Monitor-Sesion");
        hiloMonitor.setDaemon(true);
        hiloMonitor.start();
    }

    private void detenerHilos() {
        if (hiloRespaldo != null) {
            hiloRespaldo.detenerSeguramente();
        }
        if (tareaMonitor != null) {
            tareaMonitor.detenerSeguramente(hiloMonitor);
        }
    }

    private void abrirDialogoArchivos() {
        DialogoArchivosRespaldo dlg = new DialogoArchivosRespaldo(this, () -> {
            Cuenta refrescada = BancoDatos.buscarCuenta(c.getNumeroCuenta());
            if (refrescada != null) {
                this.c = refrescada;
                lblNombre.setText(c.getNombreCompleto());
                txtClave.setText(c.getNipCuenta());
                lblSaldoValor.setText(String.format("%.2f", c.getSaldo()));
            }
            cargarMovimientos();
        });
        dlg.setVisible(true);
    }
    
    private void abrirPanelAdmin() {
        javax.swing.JFrame ventanaAdmin = new javax.swing.JFrame("Potro Bank - Panel Admin");
        ventanaAdmin.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
        ventanaAdmin.setContentPane(new PanelAdmin());
        ventanaAdmin.pack();
        ventanaAdmin.setLocationRelativeTo(null);
        ventanaAdmin.setVisible(true);
    }
    
    private void abrirDialogoGestion() {
        DialogoGestionCuenta dlg = new DialogoGestionCuenta(this, () -> {
            Cuenta refrescada = BancoDatos.buscarCuenta(c.getNumeroCuenta());
            if (refrescada == null) {
                detenerHilos();
                BancoDatos.cerrarSesion();
                new VentanaPrincipal().setVisible(true);
                dispose();
                return;
            }
            this.c = refrescada;
            lblNombre.setText(c.getNombreCompleto());
            txtClave.setText(c.getNipCuenta());
            lblSaldoValor.setText(String.format("%.2f", c.getSaldo()));
            cargarMovimientos();
        });
        dlg.setVisible(true);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlUsuario = new javax.swing.JPanel();
        pnlTitulo = new javax.swing.JPanel();
        lblTitulo = new javax.swing.JLabel();
        lblNombre = new javax.swing.JLabel();
        lblNoCuenta = new javax.swing.JLabel();
        lblNoCuentaValor = new javax.swing.JLabel();
        lblClave = new javax.swing.JLabel();
        txtClave = new javax.swing.JPasswordField();
        cbxVerClave = new javax.swing.JCheckBox();
        btnTransacciones = new javax.swing.JButton();
        Separador1 = new javax.swing.JSeparator();
        scpMovimientos = new javax.swing.JScrollPane();
        tblMovimientos = new javax.swing.JTable();
        Separador2 = new javax.swing.JSeparator();
        lblMovimientos = new javax.swing.JLabel();
        btnAtras = new javax.swing.JButton();
        lblSaldo = new javax.swing.JLabel();
        lblSaldoValor = new javax.swing.JLabel();
        txtBuscarMov = new javax.swing.JTextField();
        lblRelojSesion = new javax.swing.JLabel();
        pgbRespaldo = new javax.swing.JProgressBar();
        btnPausarHilo = new javax.swing.JButton();
        cbxFiltroMov = new javax.swing.JComboBox<>();
        lblEstadoRespaldo = new javax.swing.JLabel();
        jMenuBar1 = new javax.swing.JMenuBar();
        jMenu1 = new javax.swing.JMenu();
        jMenuItem1 = new javax.swing.JMenuItem();
        jMenuItem2 = new javax.swing.JMenuItem();
        jMenu2 = new javax.swing.JMenu();
        jMenuItem3 = new javax.swing.JMenuItem();
        jMenuItem4 = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);

        pnlUsuario.setBackground(new java.awt.Color(255, 255, 255));

        pnlTitulo.setBackground(new java.awt.Color(0, 0, 204));
        pnlTitulo.setPreferredSize(new java.awt.Dimension(1000, 90));

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 48)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("POTRO BANK");

        javax.swing.GroupLayout pnlTituloLayout = new javax.swing.GroupLayout(pnlTitulo);
        pnlTitulo.setLayout(pnlTituloLayout);
        pnlTituloLayout.setHorizontalGroup(
            pnlTituloLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTituloLayout.createSequentialGroup()
                .addGap(309, 309, 309)
                .addComponent(lblTitulo)
                .addContainerGap(384, Short.MAX_VALUE))
        );
        pnlTituloLayout.setVerticalGroup(
            pnlTituloLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTituloLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(lblTitulo, javax.swing.GroupLayout.PREFERRED_SIZE, 54, Short.MAX_VALUE)
                .addGap(18, 18, 18))
        );

        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 30)); // NOI18N
        lblNombre.setText("Jesús Miguel Galindo Sánchez");

        lblNoCuenta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblNoCuenta.setText("NO.Cuenta");

        lblNoCuentaValor.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblNoCuentaValor.setText("8472046590463967");

        lblClave.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblClave.setText("Clave");

        txtClave.setEditable(false);
        txtClave.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txtClave.setText("178482");

        cbxVerClave.addActionListener(this::cbxVerClaveActionPerformed);

        btnTransacciones.setBackground(new java.awt.Color(0, 0, 204));
        btnTransacciones.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btnTransacciones.setForeground(new java.awt.Color(255, 255, 255));
        btnTransacciones.setText("Transacciones");
        btnTransacciones.addActionListener(this::btnTransaccionesActionPerformed);

        tblMovimientos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "ASUNTO", "MONTO", "FECHA", "DESTINO", "SALDO RESTANTE"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblMovimientos.setGridColor(new java.awt.Color(102, 102, 102));
        tblMovimientos.setShowHorizontalLines(true);
        scpMovimientos.setViewportView(tblMovimientos);
        if (tblMovimientos.getColumnModel().getColumnCount() > 0) {
            tblMovimientos.getColumnModel().getColumn(0).setResizable(false);
            tblMovimientos.getColumnModel().getColumn(1).setResizable(false);
            tblMovimientos.getColumnModel().getColumn(2).setResizable(false);
            tblMovimientos.getColumnModel().getColumn(3).setResizable(false);
            tblMovimientos.getColumnModel().getColumn(4).setResizable(false);
        }

        lblMovimientos.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblMovimientos.setText("Ultimos movimientos");

        btnAtras.setBackground(new java.awt.Color(0, 0, 204));
        btnAtras.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btnAtras.setForeground(new java.awt.Color(255, 255, 255));
        btnAtras.setText("Cerrar sesion");
        btnAtras.addActionListener(this::btnAtrasActionPerformed);

        lblSaldo.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblSaldo.setText("Saldo $");

        lblSaldoValor.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblSaldoValor.setText("3774");

        txtBuscarMov.addActionListener(this::txtBuscarMovActionPerformed);

        lblRelojSesion.setText("Hora: --:--:-- | Sesión: 00:00:00");

        btnPausarHilo.setText("Pausar respaldo");
        btnPausarHilo.addActionListener(this::btnPausarHiloActionPerformed);

        cbxFiltroMov.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Enviados", "Recibidos" }));
        cbxFiltroMov.addActionListener(this::cbxFiltroMovActionPerformed);

        lblEstadoRespaldo.setText("Auto-respaldo: ACTIVO");

        javax.swing.GroupLayout pnlUsuarioLayout = new javax.swing.GroupLayout(pnlUsuario);
        pnlUsuario.setLayout(pnlUsuarioLayout);
        pnlUsuarioLayout.setHorizontalGroup(
            pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUsuarioLayout.createSequentialGroup()
                .addComponent(pnlTitulo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlUsuarioLayout.createSequentialGroup()
                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(Separador2))
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addGap(26, 26, 26)
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                .addComponent(lblNoCuenta)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(lblNoCuentaValor)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnTransacciones))
                            .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                        .addComponent(lblMovimientos, javax.swing.GroupLayout.PREFERRED_SIZE, 224, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(cbxFiltroMov, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(18, 18, 18)
                                        .addComponent(txtBuscarMov, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                        .addComponent(lblClave)
                                        .addGap(18, 18, 18)
                                        .addComponent(txtClave, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(cbxVerClave, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(466, 466, 466)
                                        .addComponent(lblSaldo)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(lblSaldoValor)))
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                .addComponent(lblNombre)
                                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnPausarHilo)
                                        .addGap(30, 30, 30))
                                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                                        .addGap(56, 56, 56)
                                        .addComponent(lblEstadoRespaldo)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlUsuarioLayout.createSequentialGroup()
                                        .addComponent(pgbRespaldo, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(21, 21, 21))
                                    .addComponent(lblRelojSesion, javax.swing.GroupLayout.Alignment.TRAILING)))))
                    .addComponent(scpMovimientos, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Separador1))
                .addGap(40, 40, 40)
                .addComponent(btnAtras)
                .addGap(138, 138, 138))
        );
        pnlUsuarioLayout.setVerticalGroup(
            pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUsuarioLayout.createSequentialGroup()
                .addComponent(pnlTitulo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblNombre, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnPausarHilo))
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblRelojSesion)
                            .addComponent(lblEstadoRespaldo))
                        .addGap(7, 7, 7)
                        .addComponent(pgbRespaldo, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(Separador2, javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addComponent(lblNoCuenta)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblClave)
                            .addComponent(txtClave, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(btnTransacciones, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(lblNoCuentaValor))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(cbxVerClave)
                            .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(lblSaldo)
                                .addComponent(lblSaldoValor)))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(Separador1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(lblMovimientos)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED))
                    .addGroup(pnlUsuarioLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(cbxFiltroMov, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtBuscarMov, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(pnlUsuarioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scpMovimientos, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlUsuarioLayout.createSequentialGroup()
                        .addComponent(btnAtras)
                        .addGap(36, 36, 36))))
        );

        jMenu1.setText("Aarchivo");

        jMenuItem1.setText("jMenuItem1");
        jMenu1.add(jMenuItem1);

        jMenuItem2.setText("jMenuItem2");
        jMenu1.add(jMenuItem2);

        jMenuBar1.add(jMenu1);

        jMenu2.setText("Herramientas");

        jMenuItem3.setText("jMenuItem3");
        jMenuItem3.addActionListener(this::jMenuItem3ActionPerformed);
        jMenu2.add(jMenuItem3);

        jMenuItem4.setText("jMenuItem4");
        jMenu2.add(jMenuItem4);

        jMenuBar1.add(jMenu2);

        setJMenuBar(jMenuBar1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlUsuario, javax.swing.GroupLayout.PREFERRED_SIZE, 999, javax.swing.GroupLayout.PREFERRED_SIZE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlUsuario, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cbxVerClaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbxVerClaveActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cbxVerClaveActionPerformed

    private void btnTransaccionesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTransaccionesActionPerformed
        detenerHilos();
        new VentanaTransferir(c).setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnTransaccionesActionPerformed

    private void btnAtrasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAtrasActionPerformed
        int opcion = JOptionPane.showConfirmDialog(
                this,
                "¿Estás seguro de cerrar la sesión?",
                "Cerrar sesión",
                JOptionPane.YES_NO_OPTION
        );

        if (opcion == JOptionPane.YES_OPTION) {
            detenerHilos();
            BancoDatos.cerrarSesion();
            new VentanaPrincipal().setVisible(true);
            this.dispose();
        }
    }//GEN-LAST:event_btnAtrasActionPerformed

    private void cbxFiltroMovActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbxFiltroMovActionPerformed
        cargarMovimientos();
    }//GEN-LAST:event_cbxFiltroMovActionPerformed

    private void txtBuscarMovActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtBuscarMovActionPerformed
        cargarMovimientos();
    }//GEN-LAST:event_txtBuscarMovActionPerformed

    private void btnPausarHiloActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPausarHiloActionPerformed
        if (hiloRespaldo == null) {
            return;
        }
        if (hiloRespaldo.isPausado()) {
            hiloRespaldo.reanudar();
            btnPausarHilo.setText("Pausar respaldo");
        } else {
            hiloRespaldo.pausar();
            btnPausarHilo.setText("Reanudar respaldo");
        }
    }//GEN-LAST:event_btnPausarHiloActionPerformed

    private void jMenuItem3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItem3ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jMenuItem3ActionPerformed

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

        
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JSeparator Separador1;
    private javax.swing.JSeparator Separador2;
    private javax.swing.JButton btnAtras;
    private javax.swing.JButton btnPausarHilo;
    private javax.swing.JButton btnTransacciones;
    private javax.swing.JComboBox<String> cbxFiltroMov;
    private javax.swing.JCheckBox cbxVerClave;
    private javax.swing.JMenu jMenu1;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JMenuItem jMenuItem1;
    private javax.swing.JMenuItem jMenuItem2;
    private javax.swing.JMenuItem jMenuItem3;
    private javax.swing.JMenuItem jMenuItem4;
    private javax.swing.JLabel lblClave;
    private javax.swing.JLabel lblEstadoRespaldo;
    private javax.swing.JLabel lblMovimientos;
    private javax.swing.JLabel lblNoCuenta;
    private javax.swing.JLabel lblNoCuentaValor;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblRelojSesion;
    private javax.swing.JLabel lblSaldo;
    private javax.swing.JLabel lblSaldoValor;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JProgressBar pgbRespaldo;
    private javax.swing.JPanel pnlTitulo;
    private javax.swing.JPanel pnlUsuario;
    private javax.swing.JScrollPane scpMovimientos;
    private javax.swing.JTable tblMovimientos;
    private javax.swing.JTextField txtBuscarMov;
    private javax.swing.JPasswordField txtClave;
    // End of variables declaration//GEN-END:variables
}
