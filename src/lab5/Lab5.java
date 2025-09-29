package lab5;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.util.*;

public class Lab5 extends JFrame {

    // ==== Clase interna para estudiantes ====
    static class Estudiante {
        String nombre;
        java.util.List<Double> notas = new ArrayList<>();
        Estudiante(String nombre){ this.nombre = nombre; }
        double promedio(){
            if(notas.isEmpty()) return 0;
            double suma=0; for(double n: notas) suma+=n;
            return suma/notas.size();
        }
    }

    // ==== Variables globales ====
    private java.util.List<Estudiante> lista = new ArrayList<>();
    private DefaultTableModel tableModelDatos;
    private DefaultTableModel tableModelResumen;
    private JTable tablaDatos, tablaResumen;
    private JTextField tfNombreBuscar;
    private JPanel panelGrafico;
    private JLabel lblEstadisticas;

    // ==== Constructor ====
    public Lab5(){
        super("Historico de Notas - JFreeChart");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000,600);
        setLayout(new BorderLayout());

        // --- Panel superior ---
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnCrearTabla = new JButton("Crear tabla (manual)");
        JButton btnCargarCSV = new JButton("Cargar CSV");
        JButton btnGuardarCSV = new JButton("Guardar CSV");
        JButton btnCalcular = new JButton("Calcular Promedios");
        JButton btnMostrarHistorico = new JButton("Mostrar Historico");
        tfNombreBuscar = new JTextField(15);

        top.add(btnCrearTabla);
        top.add(btnCargarCSV);
        top.add(btnGuardarCSV);
        top.add(btnCalcular);
        top.add(new JLabel("Nombre:"));
        top.add(tfNombreBuscar);
        top.add(btnMostrarHistorico);
        add(top, BorderLayout.NORTH);

        // --- Centro: tablas y gráficos ---
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(520);

        // Tabla de datos
        tableModelDatos = new DefaultTableModel();
        tablaDatos = new JTable(tableModelDatos);
        JScrollPane spDatos = new JScrollPane(tablaDatos);

        JPanel leftBottom = new JPanel(new BorderLayout());
        JButton btnAddRow = new JButton("Agregar Estudiante");
        JButton btnRemoveRow = new JButton("Eliminar Estudiante");
        JPanel pBtns = new JPanel();
        pBtns.add(btnAddRow); pBtns.add(btnRemoveRow);
        leftBottom.add(spDatos, BorderLayout.CENTER);
        leftBottom.add(pBtns, BorderLayout.SOUTH);

        // Tabla resumen y gráficos
        JPanel right = new JPanel(new BorderLayout());
        tableModelResumen = new DefaultTableModel(new String[]{"Nombre","Promedio","Estado"},0);
        tablaResumen = new JTable(tableModelResumen);
        JScrollPane spResumen = new JScrollPane(tablaResumen);

        panelGrafico = new JPanel(new BorderLayout());
        panelGrafico.setPreferredSize(new Dimension(400,300));
        lblEstadisticas = new JLabel("Aprobo: 0%   Reprobo: 0%");

        right.add(spResumen, BorderLayout.NORTH);
        right.add(panelGrafico, BorderLayout.CENTER);
        right.add(lblEstadisticas, BorderLayout.SOUTH);

        split.setLeftComponent(leftBottom);
        split.setRightComponent(right);
        add(split, BorderLayout.CENTER);

        // --- Eventos ---
        btnCrearTabla.addActionListener(e -> {
            crearTablaInteractiva();
            procesarDatosDesdeTabla(); // actualizar inmediatamente
        });

        btnAddRow.addActionListener(e -> {
            if(tableModelDatos.getColumnCount() == 0) {
                JOptionPane.showMessageDialog(this,"Primero crea la tabla con 'Crear tabla (manual)'");
                return;
            }
            Object[] fila = new Object[tableModelDatos.getColumnCount()];
            fila[0] = "Nombre";
            for(int i=1;i<fila.length;i++) fila[i] = 0.0;
            tableModelDatos.addRow(fila);
        });

        btnRemoveRow.addActionListener(e -> {
            int r = tablaDatos.getSelectedRow();
            if(r>=0) tableModelDatos.removeRow(r);
        });

        btnCalcular.addActionListener(e -> procesarDatosDesdeTabla());

        btnMostrarHistorico.addActionListener(e -> mostrarHistorico());

        btnCargarCSV.addActionListener(e -> {
            cargarDesdeCSV();
            procesarDatosDesdeTabla(); // actualizar inmediatamente
        });

        btnGuardarCSV.addActionListener(e -> guardarACSV());

        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ==== Métodos ====

    // Crear tabla manual
    private void crearTablaInteractiva(){
        String sEst = JOptionPane.showInputDialog(this, "Cantidad de estudiantes:");
        String sNotas = JOptionPane.showInputDialog(this, "Numero de notas por estudiante:");
        try {
            int nEst = Integer.parseInt(sEst);
            int nNotas = Integer.parseInt(sNotas);
            Vector<String> cols = new Vector<>();
            cols.add("Nombre");
            for(int i=1;i<=nNotas;i++) cols.add("Nota"+i);
            tableModelDatos.setDataVector(new Vector<>(), cols);
            for(int i=0;i<nEst;i++){
                Vector<Object> row = new Vector<>();
                row.add("Estudiante"+(i+1));
                for(int j=0;j<nNotas;j++) row.add(0.0);
                tableModelDatos.addRow(row);
            }
        } catch(Exception ex){
            JOptionPane.showMessageDialog(this, "Error: ingresa numeros validos.");
        }
    }

    // Calcular promedios y actualizar resumen + gráficos
    private void procesarDatosDesdeTabla(){
        lista.clear();
        int filas = tableModelDatos.getRowCount();
        int cols = tableModelDatos.getColumnCount();
        for(int r=0;r<filas;r++){
            String nombre = String.valueOf(tableModelDatos.getValueAt(r,0));
            Estudiante est = new Estudiante(nombre);
            for(int c=1;c<cols;c++){
                Object v = tableModelDatos.getValueAt(r,c);
                double nota = 0;
                try{ nota = Double.parseDouble(String.valueOf(v)); } catch(Exception ex){}
                est.notas.add(nota);
            }
            lista.add(est);
        }
        tableModelResumen.setRowCount(0);
        int aprobados=0;
        for(Estudiante e: lista){
            double prom = Math.round(e.promedio()*100.0)/100.0;
            String estado = (e.promedio()>=3.0) ? "APROBO" : "REPROBO";
            if(e.promedio()>=3.0) aprobados++;
            tableModelResumen.addRow(new Object[]{e.nombre, prom, estado});
        }
        int total = lista.size();
        double porcA = total==0 ? 0 : (aprobados*100.0/total);
        double porcR = 100.0 - porcA;
        lblEstadisticas.setText(String.format("Aprobo: %.1f%%   Reprobo: %.1f%%", porcA, porcR));

        DefaultPieDataset pie = new DefaultPieDataset();
        pie.setValue("Aprobó", aprobados);
        pie.setValue("Reprobó", total - aprobados);
        JFreeChart chart = ChartFactory.createPieChart("Estadisticas", pie, true, true, false);
        panelGrafico.removeAll();
        panelGrafico.add(new ChartPanel(chart), BorderLayout.CENTER);
        panelGrafico.validate();
    }

    // Mostrar gráfico XY de un estudiante
    private void mostrarHistorico(){
        String nombre = tfNombreBuscar.getText().trim();
        if(nombre.isEmpty()){ JOptionPane.showMessageDialog(this,"Ingresa un nombre."); return; }
        Estudiante elegido = null;
        for(Estudiante e: lista) if(e.nombre.equalsIgnoreCase(nombre)) { elegido = e; break; }
        if(elegido==null){ JOptionPane.showMessageDialog(this,"Estudiante no existe."); return; }
        XYSeries series = new XYSeries(elegido.nombre);
        int idx = 1;
        for(Double n: elegido.notas){ series.add(idx++, n); }
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(series);
        JFreeChart xy = ChartFactory.createXYLineChart("Histórico - "+elegido.nombre,
                "Nota #", "Valor", dataset, PlotOrientation.VERTICAL, true, true, false);
        panelGrafico.removeAll();
        panelGrafico.add(new ChartPanel(xy), BorderLayout.CENTER);
        panelGrafico.validate();
    }

    // Cargar CSV
    private void cargarDesdeCSV(){
        JFileChooser fc = new JFileChooser();
        if(fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try(BufferedReader br = new BufferedReader(new FileReader(f))){
            String line;
            Vector<Vector<Object>> rows = new Vector<>();
            Vector<String> cols = null;
            while((line = br.readLine())!=null){
                if(line.trim().isEmpty()) continue;
                String[] parts = line.split(",");
                if(cols == null){
                    cols = new Vector<>();
                    cols.add("Nombre");
                    for(int i=1;i<parts.length;i++) cols.add("Nota"+i);
                }
                Vector<Object> row = new Vector<>();
                row.add(parts[0]);
                for(int i=1;i<parts.length;i++) row.add(Double.parseDouble(parts[i]));
                rows.add(row);
            }
            if(cols!=null) tableModelDatos.setDataVector(rows, cols);
            else JOptionPane.showMessageDialog(this,"CSV vacío o invalido.");
        } catch(Exception ex){
            JOptionPane.showMessageDialog(this,"Error leyendo CSV: " + ex.getMessage());
        }
    }

    // Guardar CSV
    private void guardarACSV(){
        JFileChooser fc = new JFileChooser();
        if(fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try(PrintWriter pw = new PrintWriter(new FileWriter(f))){
            int r = tableModelDatos.getRowCount();
            int c = tableModelDatos.getColumnCount();
            for(int i=0;i<r;i++){
                StringBuilder sb = new StringBuilder();
                for(int j=0;j<c;j++){
                    Object val = tableModelDatos.getValueAt(i,j);
                    sb.append(val == null ? "" : val.toString());
                    if(j<c-1) sb.append(",");
                }
                pw.println(sb.toString());
            }
            JOptionPane.showMessageDialog(this,"Guardado correctamente.");
        } catch(Exception ex){
            JOptionPane.showMessageDialog(this,"Error guardando CSV: " + ex.getMessage());
        }
    }

    // ==== main ====
    public static void main(String[] args){
        SwingUtilities.invokeLater(Lab5::new);
    }
}
