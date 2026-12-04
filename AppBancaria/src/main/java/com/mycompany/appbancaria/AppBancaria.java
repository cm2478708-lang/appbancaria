/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.appbancaria;

/**
 *
 * @author cm247
 */
//Esta es una prueba para ver si actualiza xd atte:Bilsox
//Esta es una prueba para ver si actualiza xd atte:Isaias
//EL gerson es ballet
//El gerson 
//es
//gerson
//pa probar
public class AppBancaria {

    public static void main(String[] args) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        VentanaPrincipal vp = new VentanaPrincipal();
    }
}
