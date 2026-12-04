package view;
import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.event.*;
import java.time.LocalDate;
import java.util.ArrayList;
import deportes.*;
import estadisticas.*;
import instalaciones.*;

public class ReportesGraficos extends JPanel implements ActionListener {
    private final ContextoConsola club;
    private final JComboBox<String> tipo = new JComboBox<>(new String[]{"Resultados oficiales","Desempeño por jugador","Asistencia semanal","Reservas por franja"});
    private final JComboBox<String> filtro = new JComboBox<>();
    private final JComboBox<String> temporada = new JComboBox<>();
    private final PanelSerie dibujo = new PanelSerie();
    private final JComboBox<String> pagina=new JComboBox<>();
    private boolean preparando;
    private ReportesGraficos(ContextoConsola club) {
        this.club = club;
        setLayout(new BorderLayout());
        JPanel controles = new JPanel();
        controles.add(tipo); controles.add(filtro); controles.add(temporada);
        add(controles,BorderLayout.NORTH);
        add(dibujo,BorderLayout.CENTER);
        add(pagina,BorderLayout.SOUTH); pagina.addActionListener(this);
        tipo.addActionListener(this); filtro.addActionListener(this); temporada.addActionListener(this);
        opciones(); actualizar();
    }
    static void abrir(ContextoConsola club) {
        JDialog ventana = new JDialog((JFrame)null, "Club Séneca · Reportes", true);
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.add(new ReportesGraficos(club)); ventana.setSize(900,540); ventana.setVisible(true);
    }
    private void opciones() {
        preparando=true; filtro.removeAllItems(); temporada.removeAllItems();
        int t=tipo.getSelectedIndex();
        if (t==3) {
            for (Instalacion i:club.instalaciones) filtro.addItem(i.getId());
        } else {
            for (Equipo e:club.equipos) filtro.addItem(e.getNombre()+" · "+e.getDeporte());
        }
        temporada.addItem("Todas las temporadas");
        ArrayList<String> vistas=new ArrayList<>();
        for (Competencia c:club.competencias) if (!vistas.contains(c.getTemporada())) {
            vistas.add(c.getTemporada()); temporada.addItem(c.getTemporada());
        }
        temporada.setVisible(t<2); preparando=false;
    }
    public void actionPerformed(ActionEvent e) {
        if (preparando) return;
        if (e.getSource()==pagina){dibujo.pagina(pagina.getSelectedIndex());return;}
        if (e.getSource()==tipo) opciones();
        actualizar();
    }
    private void actualizar() {
        int t=tipo.getSelectedIndex(), i=filtro.getSelectedIndex();
        Serie s=new Serie();
        String unidad="";
        if (i>=0 && t<2) {
            Equipo eq=club.equipos.get(i);
            unidad=t==0?"Partidos oficiales":("Futbol".equalsIgnoreCase(eq.getDeporte())?"Goles":"Baloncesto".equalsIgnoreCase(eq.getDeporte())?"Puntos":"Aces");
            s=oficiales(club.competencias,eq,temporada.getSelectedIndex()==0?null:(String)temporada.getSelectedItem(),t);
        } else if (i>=0 && t==2) {
            s=asistencia(club.sesiones,club.equipos.get(i));
            unidad="Asistencias registradas · 6 semanas hasta el último registro del equipo";
        } else if (i>=0 && t==3) {
            unidad="Número de reservas por bloque horario";
            for (Reserva r:club.reservas.getReservas()) if (club.instalaciones.get(i).getId().equals(r.getInstalacion().getId()))
                s.sumar(r.getBloqueHorario(),1);
        }
        preparando=true; pagina.removeAllItems();
        for(int k=0;k<s.valores.size();k+=10)pagina.addItem("Página "+(k/10+1));
        pagina.setVisible((t==1 || t==3) && s.valores.size()>10); preparando=false;
        dibujo.mostrar(t,unidad,s);
    }
    static Serie oficiales(java.util.List<Competencia> competencias,Equipo equipo,String temp,int tipo) {
        Serie s=new Serie();
        if(tipo==0){s.sumar("Victorias",0);s.sumar("Derrotas",0);s.sumar("Empates",0);}
        boolean hay=false;
        for(Competencia c:competencias) if(temp==null || temp.equals(c.getTemporada()))
            for(PartidoCompetencia p:c.getHistorialPartidos()) if(p.getEquipoOficial()==equipo){
                if(tipo==0){hay=true;s.sumar(p.empate()?"Empates":p.ganoEquipoOficial()?"Victorias":"Derrotas",1);}
                else for(EstadisticaIndividual e:p.getRegistra()){
                    int valor;
                    if(e instanceof EstadisticaFutbol) valor=((EstadisticaFutbol)e).getGoles();
                    else if(e instanceof EstadisticaBaloncesto) valor=((EstadisticaBaloncesto)e).getPuntos();
                    else if(e instanceof EstadisticaVoleibol) valor=((EstadisticaVoleibol)e).getAces();
                    else continue;
                    hay=true;s.sumar(e.getSocio().getLogin(),valor);
                }
            }
        return hay?s:new Serie();
    }
    private static boolean pertenece(Equipo eq,AsistenciaEvaluacion a){
        for(InscripcionEquipo i:eq.getNominaJugadores())
            if(i.getSocio().getLogin().equals(a.getAsiste().getLogin()))return true;
        return false;
    }
    static Serie asistencia(java.util.List<SesionEntrenamiento> sesiones,Equipo eq){
        Serie s=new Serie(); LocalDate fin=null;
        for(SesionEntrenamiento ses:sesiones) for(AsistenciaEvaluacion a:ses.getGeneraRegistros()) if(pertenece(eq,a)){
            LocalDate fecha=LocalDate.parse(ses.getFecha());
            if(fin==null || fecha.isAfter(fin))fin=fecha;
        }
        if(fin==null)return s;
        LocalDate inicio=fin.minusDays(fin.getDayOfWeek().getValue()-1).minusWeeks(5);
        for(int i=0;i<6;i++)s.sumar(inicio.plusWeeks(i).toString(),0);
        for(SesionEntrenamiento ses:sesiones){
            LocalDate fecha=LocalDate.parse(ses.getFecha());
            for(int i=0;i<6;i++){
                LocalDate semana=inicio.plusWeeks(i);
                if(!fecha.isBefore(semana) && fecha.isBefore(semana.plusWeeks(1)))
                    for(AsistenciaEvaluacion a:ses.getGeneraRegistros()) if(pertenece(eq,a) && !a.getEstadoAsistencia().equalsIgnoreCase("Falto"))s.sumar(semana.toString(),1);
            }
        }
        return s;
    }
}
