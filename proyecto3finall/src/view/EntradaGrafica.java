package view;
import javax.swing.*;
import java.awt.event.KeyListener;
import java.awt.event.KeyEvent;
import java.util.NoSuchElementException;
import salida.Mensajes;

/** Reutiliza las validaciones de enteros, fechas y decimales del P2. */
public class EntradaGrafica extends EntradaConsola {
    // Mismo patrón listener del curso, aplicado al teclado.
    private static class CampoClave extends JTextField implements KeyListener {
        private String clave="";
        CampoClave(){super(24); setEditable(false); addKeyListener(this);}
        public void keyPressed(KeyEvent e){
            if(e.getKeyCode()==KeyEvent.VK_BACK_SPACE && !clave.isEmpty()){
                clave=clave.substring(0,clave.length()-1);
                setText(getText().substring(1));
            }
        }
        public void keyReleased(KeyEvent e){}
        public void keyTyped(KeyEvent e){
            char letra=e.getKeyChar();
            if(!Character.isISOControl(letra) && !e.isControlDown() && !e.isAltDown()){
                clave+=letra; setText(getText()+"•");
            }
        }
    }
    private Object[] contenido(String titulo) {
        String texto = Mensajes.retirar();
        if (texto.isEmpty()) return new Object[]{titulo};
        String[] renglones=texto.split("\n");
        String bloque="";
        for(int i=0;i<renglones.length;i++){
            bloque+=renglones[i]+"\n";
            if((i+1)%12==0 && i+1<renglones.length){
                JOptionPane.showMessageDialog(null,bloque,"Club Séneca",JOptionPane.INFORMATION_MESSAGE);
                bloque="";
            }
        }
        return new Object[]{bloque,titulo};
    }
    public void mostrarMensajes() {
        Object[] info = contenido("");
        if (info.length > 1) JOptionPane.showMessageDialog(null,info,"Club Séneca",JOptionPane.INFORMATION_MESSAGE);
    }
    @Override public String texto(String mensaje) {
        while (true) {
            JTextField campo;
            if (mensaje.toLowerCase().contains("clave")) campo = new CampoClave();
            else campo = new JTextField(24);
            int op = JOptionPane.showConfirmDialog(null,new Object[]{contenido(mensaje),campo},
                "Club Séneca", JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
            if (op != JOptionPane.OK_OPTION) throw new NoSuchElementException("Fin de entrada");
            String valor = campo instanceof CampoClave ?
                ((CampoClave)campo).clave.trim() : campo.getText().trim();
            if (!valor.isEmpty() && !valor.contains(";")) return valor;
            Mensajes.linea("Escribe un valor no vacío y sin punto y coma.");
        }
    }
    @Override public int menu(String titulo, String[] opciones) {
        JComboBox<String> lista = new JComboBox<>(opciones);
        int op = JOptionPane.showOptionDialog(null,new Object[]{contenido(titulo),lista},
            "Club Séneca",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,
            new String[]{"Abrir","Volver / salir"},"Abrir");
        return op == 0 ? lista.getSelectedIndex()+1 : 0;
    }
}
