package view;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.event.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import deportes.*;
import estadisticas.*;
import instalaciones.*;
import ventas.*;
import Usuarios.*;

public class ReportesGraficos extends JPanel implements ActionListener {
    
    private final ContextoConsola club;
    
    private final JComboBox<String> tipo = new JComboBox<>(new String[]{
        "Resultados oficiales",
        "Desempeño por jugador",
        "Asistencia semanal",
        "Reservas por franja",
        "Ingresos netos (Últimos 5 días)",
        "Evolución Ranking (Jugador)"
    });
    
    private final JComboBox<String> filtro = new JComboBox<>();
    private final JComboBox<String> filtroEquipo = new JComboBox<>();
    private final JComboBox<String> filtroJugador = new JComboBox<>();
    private final JComboBox<String> filtroCompetencia = new JComboBox<>();
    private final JComboBox<String> temporada = new JComboBox<>();
    
    private final PanelSerie dibujo = new PanelSerie();
    private final JComboBox<String> pagina = new JComboBox<>();
    private boolean preparando;

    private ReportesGraficos(ContextoConsola club) {
        this.club = club;
        setLayout(new BorderLayout());
        JPanel controles = new JPanel();
        controles.add(tipo);
        controles.add(filtro);
        controles.add(filtroEquipo);
        controles.add(filtroJugador);
        controles.add(filtroCompetencia);
        controles.add(temporada);
        
        add(controles, BorderLayout.NORTH);
        add(dibujo, BorderLayout.CENTER);
        add(pagina, BorderLayout.SOUTH);
        
        pagina.addActionListener(this);
        tipo.addActionListener(this);
        filtro.addActionListener(this);
        filtroEquipo.addActionListener(this);
        filtroJugador.addActionListener(this);
        filtroCompetencia.addActionListener(this);
        temporada.addActionListener(this);
        
        opciones();
        actualizar();
    }

    static void abrir(ContextoConsola club) {
        JDialog ventana = new JDialog((JFrame)null, "Club Séneca · Reportes", true);
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.add(new ReportesGraficos(club));
        ventana.setSize(1000, 540);
        ventana.setVisible(true);
    }

    private void opciones() {
        preparando = true;
        
        filtro.removeAllItems();
        filtroEquipo.removeAllItems();
        filtroJugador.removeAllItems();
        filtroCompetencia.removeAllItems();
        temporada.removeAllItems();
        
        int t = tipo.getSelectedIndex();
        
        for (Equipo e : club.equipos) filtroEquipo.addItem(e.getNombre() + " · " + e.getDeporte());
        for (Socio so : club.socios) filtroJugador.addItem(so.getLogin());
        
        filtroCompetencia.addItem("Todas las competencias");
        for (Competencia c : club.competencias) filtroCompetencia.addItem(c.getNombre() + " · " + c.getTemporada());
        
        if (t == 3) {
            for (Instalacion i : club.instalaciones) filtro.addItem(i.getId());
        }
        
        temporada.addItem("Todas las temporadas");
        ArrayList<String> vistas = new ArrayList<>();
        for (Competencia c : club.competencias) {
            if (!vistas.contains(c.getTemporada())) {
                vistas.add(c.getTemporada());
                temporada.addItem(c.getTemporada());
            }
        }
        
        filtro.setVisible(t == 3);
        filtroEquipo.setVisible(t == 0 || t == 1 || t == 2);
        filtroJugador.setVisible(t == 5);
        filtroCompetencia.setVisible(t == 0);
        temporada.setVisible(t == 0 || t == 1);
        
        preparando = false;
    }

    public void actionPerformed(ActionEvent e) {
        if (preparando) return;
        if (e.getSource() == pagina) {
            dibujo.pagina(pagina.getSelectedIndex());
            return;
        }
        if (e.getSource() == tipo) opciones();
        actualizar();
    }

    private void actualizar() {
        int t = tipo.getSelectedIndex();
        Serie s = new Serie();
        String unidad = "";
        
        if (t == 4) {
            s = ingresosNetos(club.ventas);
            unidad = "Ingresos netos (sin impuestos) - Últimos 5 días";
        } else if (t == 5) {
            int idxJugador = filtroJugador.getSelectedIndex();
            s = evolucionRanking(club.socios, idxJugador, "Tenis");
            unidad = "Evolución de Ranking en Tenis";
        } else if (t == 0) {
            int idxEquipo = filtroEquipo.getSelectedIndex();
            int idxComp = filtroCompetencia.getSelectedIndex();
            if (idxEquipo >= 0) {
                Equipo eq = club.equipos.get(idxEquipo);
                String temp = temporada.getSelectedIndex() == 0 ? null : (String) temporada.getSelectedItem();
                String compFiltro = (idxComp == 0) ? null : club.competencias.get(idxComp - 1).getNombre();
                s = oficialesConFiltro(club.competencias, eq, temp, 0, compFiltro);
                unidad = "Partidos oficiales";
            }
        } else if (t == 1) {
            int idxEquipo = filtroEquipo.getSelectedIndex();
            if (idxEquipo >= 0) {
                Equipo eq = club.equipos.get(idxEquipo);
                String temp = temporada.getSelectedIndex() == 0 ? null : (String) temporada.getSelectedItem();
                unidad = ("Futbol".equalsIgnoreCase(eq.getDeporte()) ? "Goles" :
                          "Baloncesto".equalsIgnoreCase(eq.getDeporte()) ? "Puntos" : "Aces");
                s = oficiales(club.competencias, eq, temp, 1);
            }
        } else if (t == 2) {
            int idxEquipo = filtroEquipo.getSelectedIndex();
            if (idxEquipo >= 0) {
                s = asistencia(club.sesiones, club.equipos.get(idxEquipo));
                unidad = "Asistencias registradas · 6 semanas";
            }
        } else if (t == 3) {
            int i = filtro.getSelectedIndex();
            if (i >= 0) {
                unidad = "Número de reservas por bloque horario";
                for (Reserva r : club.reservas.getReservas()) {
                    if (club.instalaciones.get(i).getId().equals(r.getInstalacion().getId()))
                        s.sumar(r.getBloqueHorario(), 1);
                }
            }
        }
        
        preparando = true;
        pagina.removeAllItems();
        for (int k = 0; k < s.valores.size(); k += 10) pagina.addItem("Página " + (k / 10 + 1));
        pagina.setVisible((t == 1 || t == 3) && s.valores.size() > 10);
        preparando = false;
        dibujo.mostrar(t, unidad, s);
    }

    static Serie evolucionRanking(List<Socio> socios, int indiceSocio, String disciplina) {
        Serie s = new Serie();
        if (indiceSocio < 0 || indiceSocio >= socios.size()) return s;
        Socio socio = socios.get(indiceSocio);
        java.util.Map<String, Integer> historial = socio.getHistorialRanking(disciplina);
        List<String> fechas = new ArrayList<>(historial.keySet());
        java.util.Collections.sort(fechas);
        for (String fecha : fechas) {
            s.sumar(fecha, historial.get(fecha));
        }
        return s;
    }

    static Serie ingresosNetos(List<Venta> ventas) {
        Serie s = new Serie();
        s.sumar("Tienda", 0);
        s.sumar("Cafeteria", 0);
        s.sumar("Mensualidades", 0);

        LocalDate hoy = LocalDate.now();
        LocalDate hace5Dias = hoy.minusDays(5);

        for (Venta v : ventas) {
            LocalDate fechaVenta;
            try {
                fechaVenta = LocalDate.parse(v.getFecha());
            } catch (Exception e) {
                continue;
            }
            if (fechaVenta.isBefore(hace5Dias) || fechaVenta.isAfter(hoy)) continue;

            double netoTienda = v.getSubtotalTienda() / 1.19;
            s.sumar("Tienda", (int) Math.round(netoTienda));

            double netoCafeteria = v.getSubtotalCafeteria() / 1.08;
            s.sumar("Cafeteria", (int) Math.round(netoCafeteria));

            if (v.getDiscriminacionRubros() != null && v.getDiscriminacionRubros().startsWith("Mensualidades:")) {
                try {
                    String montoStr = v.getDiscriminacionRubros().split(":")[1];
                    s.sumar("Mensualidades", (int) Math.round(Double.parseDouble(montoStr)));
                } catch (Exception e) {
                }
            }
        }
        return s;
    }

    static Serie oficialesConFiltro(List<Competencia> competencias, Equipo equipo, String temp, int tipo, String nombreCompetencia) {
        Serie s = new Serie();
        if (tipo == 0) {
            s.sumar("Victorias", 0);
            s.sumar("Derrotas", 0);
            s.sumar("Empates", 0);
        }
        boolean hay = false;
        for (Competencia c : competencias) {
            if (temp != null && !temp.equals(c.getTemporada())) continue;
            if (nombreCompetencia != null && !c.getNombre().equals(nombreCompetencia)) continue;
            
            for (PartidoCompetencia p : c.getHistorialPartidos()) {
                if (p.getEquipoOficial() == equipo) {
                    if (tipo == 0) {
                        hay = true;
                        s.sumar(p.empate() ? "Empates" : (p.ganoEquipoOficial() ? "Victorias" : "Derrotas"), 1);
                    } else {
                        for (EstadisticaIndividual e : p.getRegistra()) {
                            int valor;
                            if (e instanceof EstadisticaFutbol) valor = ((EstadisticaFutbol)e).getGoles();
                            else if (e instanceof EstadisticaBaloncesto) valor = ((EstadisticaBaloncesto)e).getPuntos();
                            else if (e instanceof EstadisticaVoleibol) valor = ((EstadisticaVoleibol)e).getAces();
                            else continue;
                            hay = true;
                            s.sumar(e.getSocio().getLogin(), valor);
                        }
                    }
                }
            }
        }
        return hay ? s : new Serie();
    }

    static Serie oficiales(List<Competencia> competencias, Equipo equipo, String temp, int tipo) {
        Serie s = new Serie();
        if (tipo == 0) {
            s.sumar("Victorias", 0);
            s.sumar("Derrotas", 0);
            s.sumar("Empates", 0);
        }
        boolean hay = false;
        for (Competencia c : competencias) {
            if (temp == null || temp.equals(c.getTemporada())) {
                for (PartidoCompetencia p : c.getHistorialPartidos()) {
                    if (p.getEquipoOficial() == equipo) {
                        if (tipo == 0) {
                            hay = true;
                            s.sumar(p.empate() ? "Empates" : (p.ganoEquipoOficial() ? "Victorias" : "Derrotas"), 1);
                        } else {
                            for (EstadisticaIndividual e : p.getRegistra()) {
                                int valor;
                                if (e instanceof EstadisticaFutbol) valor = ((EstadisticaFutbol)e).getGoles();
                                else if (e instanceof EstadisticaBaloncesto) valor = ((EstadisticaBaloncesto)e).getPuntos();
                                else if (e instanceof EstadisticaVoleibol) valor = ((EstadisticaVoleibol)e).getAces();
                                else continue;
                                hay = true;
                                s.sumar(e.getSocio().getLogin(), valor);
                            }
                        }
                    }
                }
            }
        }
        return hay ? s : new Serie();
    }

    private static boolean pertenece(Equipo eq, AsistenciaEvaluacion a) {
        for (InscripcionEquipo i : eq.getNominaJugadores()) {
            if (i.getSocio().getLogin().equals(a.getAsiste().getLogin())) return true;
        }
        return false;
    }

    static Serie asistencia(List<SesionEntrenamiento> sesiones, Equipo eq) {
        Serie s = new Serie();
        LocalDate fin = null;
        for (SesionEntrenamiento ses : sesiones) {
            for (AsistenciaEvaluacion a : ses.getGeneraRegistros()) {
                if (pertenece(eq, a)) {
                    LocalDate fecha = LocalDate.parse(ses.getFecha());
                    if (fin == null || fecha.isAfter(fin)) fin = fecha;
                }
            }
        }
        if (fin == null) return s;
        LocalDate inicio = fin.minusDays(fin.getDayOfWeek().getValue() - 1).minusWeeks(5);
        for (int i = 0; i < 6; i++) s.sumar(inicio.plusWeeks(i).toString(), 0);
        for (SesionEntrenamiento ses : sesiones) {
            LocalDate fecha = LocalDate.parse(ses.getFecha());
            for (int i = 0; i < 6; i++) {
                LocalDate semana = inicio.plusWeeks(i);
                if (!fecha.isBefore(semana) && fecha.isBefore(semana.plusWeeks(1))) {
                    for (AsistenciaEvaluacion a : ses.getGeneraRegistros()) {
                        if (pertenece(eq, a) && !a.getEstadoAsistencia().equalsIgnoreCase("Falto")) {
                            s.sumar(semana.toString(), 1);
                        }
                    }
                }
            }
        }
        return s;
    }
}