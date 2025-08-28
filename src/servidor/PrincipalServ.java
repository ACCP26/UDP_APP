package servidor;

import dto.ArchivosInfo;
import dto.Datagrama;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PrincipalServ extends JFrame{

    private final int PORT = 12345;
    private Map<String, InetAddress> clientesConectados = new HashMap<>();
    private Map<String, Integer> puertosClientes = new HashMap<>();
    private DatagramSocket socketudp;
    private boolean servidorActivo = false;

    private JButton btnIniciar;
    private JButton btnDetener;
    private JButton btnLimpiar;
    private JTextArea txtLog;
    private JList<String> listaClientes;
    private JLabel lblEstado;
    private JLabel lblClientesConectados;

    public PrincipalServ() {
        initComponents();
        this.txtLog.setEditable(false);
        actualizarEstadoServidor(false);
    }

    private void initComponents() {
        setTitle("Servidor UDP - Ferink");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Panel superior - Control del servidor
        JPanel panelControl = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        panelControl.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Control del Servidor",
                TitledBorder.CENTER,
                TitledBorder.TOP,
                new Font("Tahoma", Font.BOLD, 12),
                new Color(0, 102, 204)
        ));

        btnIniciar = new JButton("Iniciar Servidor");
        btnIniciar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnIniciar.setBackground(new Color(76, 175, 80));
        btnIniciar.setForeground(Color.WHITE);
        btnIniciar.addActionListener(e -> iniciar());

        btnDetener = new JButton("Detener Servidor");
        btnDetener.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnDetener.setBackground(new Color(244, 67, 54));
        btnDetener.setForeground(Color.WHITE);
        btnDetener.setEnabled(false);
        btnDetener.addActionListener(e -> detener());

        btnLimpiar = new JButton("Limpiar Log");
        btnLimpiar.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnLimpiar.addActionListener(e -> txtLog.setText(""));

        panelControl.add(btnIniciar);
        panelControl.add(btnDetener);
        panelControl.add(btnLimpiar);

        // Panel de estado
        JPanel panelEstado = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        panelEstado.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        lblEstado = new JLabel("Servidor: DETENIDO");
        lblEstado.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblEstado.setForeground(Color.RED);

        lblClientesConectados = new JLabel("Clientes: 0");
        lblClientesConectados.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblClientesConectados.setForeground(new Color(0, 102, 204));

        panelEstado.add(lblEstado);
        panelEstado.add(Box.createHorizontalStrut(20));
        panelEstado.add(lblClientesConectados);

        // Panel principal central
        JPanel panelCentral = new JPanel(new GridLayout(1, 2, 10, 10));
        panelCentral.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Panel de log
        JPanel panelLog = new JPanel(new BorderLayout());
        panelLog.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Registro de Actividad",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Tahoma", Font.BOLD, 11),
                Color.DARK_GRAY
        ));

        txtLog = new JTextArea();
        txtLog.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtLog.setBackground(new Color(240, 240, 240));
        JScrollPane scrollLog = new JScrollPane(txtLog);
        scrollLog.setPreferredSize(new Dimension(400, 300));
        panelLog.add(scrollLog, BorderLayout.CENTER);

        // Panel de clientes conectados
        JPanel panelClientes = new JPanel(new BorderLayout());
        panelClientes.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Clientes Conectados",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Tahoma", Font.BOLD, 11),
                Color.DARK_GRAY
        ));

        listaClientes = new JList<>();
        listaClientes.setFont(new Font("Tahoma", Font.PLAIN, 12));
        JScrollPane scrollClientes = new JScrollPane(listaClientes);
        scrollClientes.setPreferredSize(new Dimension(150, 300));
        panelClientes.add(scrollClientes, BorderLayout.CENTER);

        panelCentral.add(panelLog);
        panelCentral.add(panelClientes);

        // Agregar componentes al frame principal
        add(panelControl, BorderLayout.NORTH);
        add(panelEstado, BorderLayout.CENTER);
        add(panelCentral, BorderLayout.SOUTH);

        // Configuración final de la ventana
        pack();
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);
    }

    private void actualizarEstadoServidor(boolean activo) {
        if (activo) {
            lblEstado.setText("Servidor: ACTIVO - Puerto " + PORT);
            lblEstado.setForeground(new Color(0, 153, 0));
            btnIniciar.setEnabled(false);
            btnDetener.setEnabled(true);
        } else {
            lblEstado.setText("Servidor: DETENIDO");
            lblEstado.setForeground(Color.RED);
            btnIniciar.setEnabled(true);
            btnDetener.setEnabled(false);
        }
    }

    private void actualizarListaClientesGUI() {
        SwingUtilities.invokeLater(() -> {
            String[] clientes = clientesConectados.keySet().toArray(new String[0]);
            listaClientes.setListData(clientes);
            lblClientesConectados.setText("Clientes: " + clientes.length);
        });
    }

    public void iniciar() {
        txtLog.append("[" + getTimestamp() + "] Iniciando servidor UDP en puerto " + PORT + "...\n");

        new Thread(() -> {
            try {
                socketudp = new DatagramSocket(PORT);
                servidorActivo = true;
                actualizarEstadoServidor(true);

                txtLog.append("[" + getTimestamp() + "] Servidor iniciado correctamente\n");
                txtLog.append("[" + getTimestamp() + "] Esperando conexiones...\n");

                byte[] buf = new byte[65507];

                while (servidorActivo) {
                    DatagramPacket dp = new DatagramPacket(buf, buf.length);
                    socketudp.receive(dp);
                    procesarMensaje(dp);
                }

            } catch (SocketException ex) {
                txtLog.append("[" + getTimestamp() + "] ERROR: " + ex.getMessage() + "\n");
                Logger.getLogger(PrincipalServ.class.getName()).log(Level.SEVERE, null, ex);
            } catch (IOException ex) {
                txtLog.append("[" + getTimestamp() + "] ERROR: " + ex.getMessage() + "\n");
                Logger.getLogger(PrincipalServ.class.getName()).log(Level.SEVERE, null, ex);
            } finally {
                actualizarEstadoServidor(false);
            }
        }).start();
    }

    private void detener() {
        servidorActivo = false;
        if (socketudp != null && !socketudp.isClosed()) {
            socketudp.close();
        }
        txtLog.append("[" + getTimestamp() + "] Servidor detenido\n");
        actualizarEstadoServidor(false);

        // Limpiar lista de clientes
        clientesConectados.clear();
        puertosClientes.clear();
        actualizarListaClientesGUI();
    }

    private String getTimestamp() {
        return java.time.LocalTime.now().toString().substring(0, 8);
    }

    private void procesarMensaje(DatagramPacket dp) {
        try {
            Object objeto = Datagrama.deserializarObjeto(dp.getData());

            if (objeto instanceof String) {
                String mensaje = (String) objeto;

                if (mensaje.startsWith("CONEXION:")) {
                    String nombreUsuario = mensaje.substring(9);
                    clientesConectados.put(nombreUsuario, dp.getAddress());
                    puertosClientes.put(nombreUsuario, dp.getPort());

                    txtLog.append("[" + getTimestamp() + "] Cliente conectado: " + nombreUsuario + "\n");
                    broadcastListaClientes();
                    actualizarListaClientesGUI();

                } else if (mensaje.startsWith("MENSAJE:")) {
                    String[] partes = mensaje.split(":", 4);
                    if (partes.length == 4) {
                        String remitente = partes[1];
                        String destinatario = partes[2];
                        String contenido = partes[3];

                        InetAddress destino = clientesConectados.get(destinatario);
                        Integer puertoDestino = puertosClientes.get(destinatario);

                        if (destino != null && puertoDestino != null) {
                            byte[] datosSerializados = Datagrama.serializarObjeto(mensaje);
                            DatagramPacket paquete = new DatagramPacket(
                                    datosSerializados,
                                    datosSerializados.length,
                                    destino,
                                    puertoDestino
                            );
                            socketudp.send(paquete);
                            txtLog.append("[" + getTimestamp() + "] Mensaje de " + remitente + " para " + destinatario + "\n");
                        }
                    }
                } else {
                    txtLog.append("[" + getTimestamp() + "] Mensaje recibido: " + mensaje + "\n");
                }

            } else if (objeto instanceof ArchivosInfo) {
                ArchivosInfo fileInfo = (ArchivosInfo) objeto;
                reenviarArchivo(fileInfo, dp);
            }

        } catch (Exception ex) {
            txtLog.append("[" + getTimestamp() + "] ERROR procesando mensaje: " + ex.getMessage() + "\n");
            Logger.getLogger(PrincipalServ.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private void broadcastListaClientes() {
        String listaClientes = String.join(",", clientesConectados.keySet());
        String mensaje = "CLIENTES:" + listaClientes;

        for (String cliente : clientesConectados.keySet()) {
            try {
                byte[] datos = Datagrama.serializarObjeto(mensaje);
                DatagramPacket paquete = new DatagramPacket(
                        datos,
                        datos.length,
                        clientesConectados.get(cliente),
                        puertosClientes.get(cliente)
                );
                socketudp.send(paquete);
            } catch (IOException ex) {
                txtLog.append("[" + getTimestamp() + "] ERROR enviando lista a " + cliente + ": " + ex.getMessage() + "\n");
            }
        }
    }

    private void reenviarArchivo(ArchivosInfo fileInfo, DatagramPacket dpOriginal) {
        try {
            InetAddress destino = clientesConectados.get(fileInfo.getDestinatario());
            Integer puertoDestino = puertosClientes.get(fileInfo.getDestinatario());

            if (destino != null && puertoDestino != null) {
                byte[] datosSerializados = Datagrama.serializarObjeto(fileInfo);
                DatagramPacket paquete = new DatagramPacket(
                        datosSerializados,
                        datosSerializados.length,
                        destino,
                        puertoDestino
                );
                socketudp.send(paquete);

                txtLog.append("[" + getTimestamp() + "] Archivo reenviado: " + fileInfo.getNombreArchivo() +
                        " de " + fileInfo.getRemitente() + " a " + fileInfo.getDestinatario() + "\n");
            }

        } catch (IOException ex) {
            txtLog.append("[" + getTimestamp() + "] ERROR reenviando archivo: " + ex.getMessage() + "\n");
        }
    }

    public static void main(String args[]) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            PrincipalServ servidor = new PrincipalServ();
            servidor.setVisible(true);
        });
    }

}
