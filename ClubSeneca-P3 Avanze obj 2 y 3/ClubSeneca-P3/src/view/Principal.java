package view;

public class Principal {
    public static void main(String[] args) {
        salida.Mensajes.activarVentanas();
        AplicacionConsola.ejecutar(0, new EntradaGrafica());
    }
}