package view;
import javax.swing.JPanel;
import java.awt.*;

class PanelSerie extends JPanel {
    private int tipo;
    private String unidad="";
    private Serie serie=new Serie();
    private final Color[] colores={new Color(32,119,110),new Color(177,76,61),new Color(181,140,47)};
    private int pagina;
    void pagina(int numero){pagina=Math.max(0,numero);repaint();}
    void mostrar(int tipo,String unidad,Serie serie){
        this.tipo=tipo;this.unidad=unidad;this.serie=serie;
        pagina=0; repaint();
    }
    @Override public void paint(Graphics g){
        super.paint(g);
        Graphics2D d=(Graphics2D)g;
        d.setColor(Color.DARK_GRAY);d.drawString(unidad,20,28);
        int n=serie.valores.size(),max=1,total=0;
        if(n==0){d.drawString("Sin registros para este filtro.",20,70);return;}
        for(int v:serie.valores){max=Math.max(max,v);total+=v;}
        int angulo=0, previoX=0,previoY=0;
        boolean barras = tipo==1 || tipo==3 || tipo==4;
        int inicio = barras ? pagina*10 : 0;
        int fin = barras ? Math.min(n,inicio+10) : n;
        for(int i=inicio;i<fin;i++){
            int v=serie.valores.get(i),y=64+(i-inicio)*27;
            d.setColor(colores[tipo==0?i%3:0]);
            if(tipo==0){
                int a=(i==n-1?360-angulo:(int)Math.round(360.0*v/total));
                d.fillArc(30,60,200,200,angulo,a);angulo+=a;
                d.drawString(serie.etiquetas.get(i)+": "+v,260,y);
            } else if(tipo==2 || tipo==5){ // Líneas
                int x=60+i*110,py=215-(int)(150.0*v/max);
                if(i>0)d.drawLine(previoX,previoY,x,py);
                d.fillOval(x-3,py-3,7,7);d.drawString(""+v,x+5,py-6);
                d.drawString(serie.etiquetas.get(i),x-32,245);previoX=x;previoY=py;
            } else {
                int ancho=(int)(320.0*v/max);
                d.drawString(serie.etiquetas.get(i),20,y);
                d.fillRect(300,y-13,ancho,16);d.drawString(""+v,310+ancho,y);
            }
        }
    }
}