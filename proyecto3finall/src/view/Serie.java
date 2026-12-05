package view;
import java.util.ArrayList;
/** Pares etiqueta/valor para un solo filtro. */
class Serie {
    final ArrayList<String> etiquetas=new ArrayList<>();
    final ArrayList<Integer> valores=new ArrayList<>();
    void sumar(String etiqueta,int cantidad){
        int i=etiquetas.indexOf(etiqueta);
        if(i<0){etiquetas.add(etiqueta);valores.add(cantidad);}
        else valores.set(i,valores.get(i)+cantidad);
    }
}
