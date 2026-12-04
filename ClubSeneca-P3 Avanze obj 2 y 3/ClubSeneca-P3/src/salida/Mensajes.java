package salida;
public class Mensajes {
    private static boolean ventanas;
    private static String texto = "";
    public static void activarVentanas() { ventanas = true; }
    public static void linea() { linea(""); }
    public static void linea(Object mensaje) {
        if (ventanas) texto += mensaje + "\n";
        else System.out.println(mensaje);
    }
    public static String retirar() {
        String anterior = texto;
        texto = "";
        return anterior;
    }
}
