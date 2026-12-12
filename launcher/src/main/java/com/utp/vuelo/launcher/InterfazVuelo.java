package com.utp.vuelo.launcher;

import com.utp.vuelo.api.FaseVuelo;
import com.utp.vuelo.core.Config;
import com.utp.vuelo.core.ConfigJson;
import com.utp.vuelo.dominio.Escenario;
import com.utp.vuelo.dominio.Punto;
import com.utp.vuelo.dominio.RegistroDecision;
import com.utp.vuelo.dominio.Vuelo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Interfaz gráfica para configurar y ejecutar una simulación de vuelo personalizada. */
public final class InterfazVuelo {
    private final JFrame ventana = new JFrame("Sistema adaptativo de simulación de vuelo");
    private final JTextField nombre = new JTextField("vuelo-personalizado");
    private final JSpinner altitudInicial = new JSpinner(new SpinnerNumberModel(300.0, 0.0, 20000.0, 50.0));
    private final JSpinner altitudObjetivo = new JSpinner(new SpinnerNumberModel(600.0, 0.0, 20000.0, 50.0));
    private final JSpinner combustible = new JSpinner(new SpinnerNumberModel(5000.0, 0.0, 100000.0, 100.0));
    private final JSpinner duracion = new JSpinner(new SpinnerNumberModel(180.0, 1.0, 3600.0, 10.0));
    private final JSlider turbulencia = new JSlider(0, 100, 30);
    private final JComboBox<FaseVuelo> fase = new JComboBox<>(FaseVuelo.values());
    private final JTextArea resultados = new JTextArea();
    private final JButton ejecutar = new JButton("Iniciar simulación");
    private final JLabel estado = new JLabel("Configura los parámetros y ejecuta tu vuelo.");

    private InterfazVuelo() {
        construirVentana();
    }

    public static void mostrar() {
        SwingUtilities.invokeLater(() -> new InterfazVuelo().ventana.setVisible(true));
    }

    private void construirVentana() {
        ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        ventana.setSize(900, 700);
        ventana.setMinimumSize(new Dimension(760, 600));
        ventana.setLocationRelativeTo(null);

        JPanel raiz = new JPanel(new BorderLayout(14, 14));
        raiz.setBorder(new EmptyBorder(18, 18, 18, 18));
        raiz.setBackground(new Color(24, 32, 48));

        JLabel titulo = new JLabel("SIMULADOR ADAPTATIVO DE VUELO");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel subtitulo = new JLabel("Configura las condiciones del vuelo y observa cómo se adapta el controlador.");
        subtitulo.setForeground(new Color(190, 202, 218));
        JPanel encabezado = new JPanel(new GridLayout(2, 1, 0, 5));
        encabezado.setOpaque(false);
        encabezado.add(titulo);
        encabezado.add(subtitulo);
        raiz.add(encabezado, BorderLayout.NORTH);

        JPanel contenido = new JPanel(new GridLayout(1, 2, 14, 0));
        contenido.setOpaque(false);
        contenido.add(panelConfiguracion());
        contenido.add(panelResultados());
        raiz.add(contenido, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        estado.setForeground(new Color(205, 215, 228));
        ejecutar.setFont(new Font("SansSerif", Font.BOLD, 14));
        ejecutar.setBackground(new Color(38, 132, 220));
        ejecutar.setForeground(Color.WHITE);
        ejecutar.setFocusPainted(false);
        ejecutar.addActionListener(e -> ejecutarSimulacion());
        pie.add(estado, BorderLayout.CENTER);
        pie.add(ejecutar, BorderLayout.EAST);
        raiz.add(pie, BorderLayout.SOUTH);

        ventana.setContentPane(raiz);
    }

    private JPanel panelConfiguracion() {
        JPanel panel = tarjeta("PARÁMETROS DEL VUELO");
        JPanel campos = new JPanel(new GridBagLayout());
        campos.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 8, 7, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        agregarCampo(campos, c, "Nombre del escenario", nombre);
        agregarCampo(campos, c, "Altitud inicial (metros)", altitudInicial);
        agregarCampo(campos, c, "Altitud objetivo (metros)", altitudObjetivo);
        agregarCampo(campos, c, "Combustible inicial (kg)", combustible);
        agregarCampo(campos, c, "Duración (segundos)", duracion);
        turbulencia.setMajorTickSpacing(25);
        turbulencia.setMinorTickSpacing(5);
        turbulencia.setPaintTicks(true);
        turbulencia.setPaintLabels(true);
        turbulencia.setOpaque(false);
        JPanel turbPanel = new JPanel(new BorderLayout(4, 4));
        turbPanel.setOpaque(false);
        JLabel valorTurb = new JLabel("0.30");
        turbulencia.addChangeListener(e -> valorTurb.setText(String.format(Locale.US, "%.2f", turbulencia.getValue() / 100.0)));
        turbPanel.add(turbulencia, BorderLayout.CENTER);
        turbPanel.add(valorTurb, BorderLayout.EAST);
        agregarCampo(campos, c, "Intensidad de turbulencia (0.00 a 1.00)", turbPanel);
        agregarCampo(campos, c, "Fase del vuelo", fase);
        c.gridy++; c.gridwidth = 2; c.weighty = 1;
        JLabel ayuda = new JLabel("Los valores se aplican durante toda esta simulación.");
        ayuda.setForeground(new Color(190, 202, 218));
        campos.add(ayuda, c);
        panel.add(campos, BorderLayout.CENTER);
        return panel;
    }

    private JPanel panelResultados() {
        JPanel panel = tarjeta("RESULTADOS Y DECISIONES");
        resultados.setEditable(false);
        resultados.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        resultados.setBackground(new Color(13, 20, 32));
        resultados.setForeground(new Color(218, 230, 242));
        resultados.setText("Aquí aparecerán:\n\n• Controladores seleccionados\n• Motivo de cada cambio\n• Error medio de altitud\n• Combustible consumido\n• Trayectoria del vuelo\n");
        panel.add(new JScrollPane(resultados), BorderLayout.CENTER);
        return panel;
    }

    private JPanel tarjeta(String titulo) {
        JPanel p = new JPanel(new BorderLayout(8, 10));
        p.setBackground(new Color(38, 52, 72));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(72, 92, 120), 1),
                new EmptyBorder(12, 12, 12, 12)));
        JLabel label = new JLabel(titulo);
        label.setForeground(new Color(120, 190, 255));
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        p.add(label, BorderLayout.NORTH);
        return p;
    }

    private void agregarCampo(JPanel panel, GridBagConstraints c, String texto, Component componente) {
        c.gridy++; c.gridwidth = 2;
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(new Color(226, 234, 244));
        panel.add(etiqueta, c);
        c.gridy++;
        panel.add(componente, c);
    }

    private void ejecutarSimulacion() {
        final Escenario escenario;
        try {
            String nombreEscenario = nombre.getText().trim();
            if (nombreEscenario.isEmpty()) throw new IllegalArgumentException("Escribe un nombre para el escenario.");
            double inicial = ((Number) altitudInicial.getValue()).doubleValue();
            double objetivo = ((Number) altitudObjetivo.getValue()).doubleValue();
            double fuel = ((Number) combustible.getValue()).doubleValue();
            double segundos = ((Number) duracion.getValue()).doubleValue();
            double turb = turbulencia.getValue() / 100.0;
            FaseVuelo faseElegida = (FaseVuelo) fase.getSelectedItem();
            escenario = new Escenario(nombreEscenario, segundos, inicial, fuel, System.nanoTime(),
                    t -> objetivo, t -> faseElegida, t -> turb);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(ventana, ex.getMessage(), "Parámetros inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ejecutar.setEnabled(false);
        estado.setText("Simulando vuelo...");
        resultados.setText("Ejecutando el motor adaptativo. Espera un momento...");
        new SwingWorker<Vuelo, Void>() {
            @Override protected Vuelo doInBackground() {
                Config config = ConfigJson.cargar(Path.of("config", "config.json"));
                return Escenarios.correr(escenario, config);
            }
            @Override protected void done() {
                ejecutar.setEnabled(true);
                try {
                    Vuelo vuelo = get();
                    mostrarResultado(vuelo);
                    guardarCsv(vuelo);
                    estado.setText("Simulación completada. CSV guardado en output.");
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() == null ? ex : ex.getCause();
                    estado.setText("La simulación no pudo completarse.");
                    resultados.setText("ERROR: " + causa.getMessage());
                    JOptionPane.showMessageDialog(ventana, causa.getMessage(), "Error de simulación", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void mostrarResultado(Vuelo vuelo) {
        StringBuilder sb = new StringBuilder();
        sb.append("ESCENARIO: ").append(vuelo.escenario()).append('\n');
        sb.append("Controlador final: ").append(vuelo.controladorFinal()).append("\n\n");
        sb.append("REGISTRO DE DECISIONES\n---------------------\n");
        for (RegistroDecision d : vuelo.decisiones()) {
            sb.append(String.format(Locale.US, "t=%6.1fs | %-14s | error=%6.2f%% | turb=%.2f%n  %s%n",
                    d.tiempo(), d.controlador(), d.errorPct(), d.turbulencia(), d.motivo()));
        }
        sb.append("\nRESUMEN\n-------\n");
        sb.append(String.format(Locale.US, "Cambios de controlador: %d%nError medio: %.2f m%nCombustible usado: %.1f kg%nPuntos de trayectoria: %d%n",
                vuelo.cambios(), vuelo.errorMedioM(), vuelo.combustibleUsado(), vuelo.trayectoria().size()));
        sb.append("\nÚLTIMOS PUNTOS DE TRAYECTORIA\n-----------------------------\n");
        int inicio = Math.max(0, vuelo.trayectoria().size() - 12);
        for (int i = inicio; i < vuelo.trayectoria().size(); i++) {
            Punto p = vuelo.trayectoria().get(i);
            sb.append(String.format(Locale.US, "t=%6.1fs | altitud=%8.2f m | objetivo=%8.2f m | %s%n",
                    p.tiempo(), p.altitud(), p.objetivo(), p.controlador()));
        }
        resultados.setText(sb.toString());
        resultados.setCaretPosition(0);
    }

    private void guardarCsv(Vuelo vuelo) throws IOException {
        Files.createDirectories(Path.of("output"));
        StringBuilder csv = new StringBuilder("tiempo,altitud,objetivo,controlador\n");
        for (Punto p : vuelo.trayectoria()) {
            csv.append(String.format(Locale.US, "%.1f,%.2f,%.2f,%s%n", p.tiempo(), p.altitud(), p.objetivo(), p.controlador()));
        }
        String archivo = vuelo.escenario().replaceAll("[^a-zA-Z0-9_-]", "_") + ".csv";
        Files.writeString(Path.of("output", archivo), csv.toString());
    }

}
