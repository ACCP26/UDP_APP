package cliente;

import dto.ArchivosInfo;
import dto.Datagrama;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PrincipalCli extends JFrame {
    private final int PORT = 12345;
    private String nombreUsuario;
    private Map<String, InetAddress> clientesConectados = new HashMap<>();
    private DatagramSocket canal;
    private boolean escuchando = false;

    private JButton btConectar;
    private JButton btEnviarArchivo;
    private JList<String> clientesList;
    private JButton btEnviar;
    private JLabel jLabel1;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JScrollPane jScrollPane1;
    private JScrollPane clientesScroll;
    private JTextArea mensajesTxt;
    private JTextField mensajeTxt;

    public PrincipalCli() {
        initComponents();
        this.btEnviar.setEnabled(false);
        this.btConectar.setEnabled(true);
        this.btEnviarArchivo.setEnabled(false);
        this.mensajesTxt.setEditable(false);

        // Solicitar nombre de usuario
        this.nombreUsuario = JOptionPane.showInputDialog(this, "Ingrese su nombre de usuario:");
        if (nombreUsuario == null || nombreUsuario.trim().isEmpty()) {
            nombreUsuario = "Usuario" + System.currentTimeMillis();
        }
        this.setTitle("Cliente - " + nombreUsuario);
    }

    private void initComponents() {
        this.setTitle("Cliente UDP");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        // Usar BorderLayout con paneles para mejor organización
        getContentPane().setLayout(new BorderLayout(10, 10));

        // Panel superior para conexión y lista de clientes
        JPanel panelSuperior = new JPanel(new BorderLayout(10, 10));
        panelSuperior.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Panel de conexión
        JPanel panelConexion = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btConectar = new JButton("Conectar al Servidor");
        btConectar.addActionListener(e -> conectarServidor());
        panelConexion.add(btConectar);

        // Panel de lista de clientes
        JPanel panelClientes = new JPanel(new BorderLayout(5, 5));
        jLabel3 = new JLabel("Clientes Conectados:");
        clientesList = new JList<>();
        clientesScroll = new JScrollPane(clientesList);
        clientesScroll.setPreferredSize(new Dimension(150, 120));

        panelClientes.add(jLabel3, BorderLayout.NORTH);
        panelClientes.add(clientesScroll, BorderLayout.CENTER);

        panelSuperior.add(panelConexion, BorderLayout.WEST);
        panelSuperior.add(panelClientes, BorderLayout.EAST);

        // Panel central para mensajes
        JPanel panelCentral = new JPanel(new BorderLayout(10, 10));
        panelCentral.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        jLabel1 = new JLabel("CLIENTE UDP: " + nombreUsuario);
        jLabel1.setFont(new Font("Tahoma", Font.BOLD, 14));
        jLabel1.setForeground(new Color(204, 0, 0));

        mensajesTxt = new JTextArea();
        mensajesTxt.setEditable(false);
        mensajesTxt.setRows(10);
        jScrollPane1 = new JScrollPane(mensajesTxt);

        panelCentral.add(jLabel1, BorderLayout.NORTH);
        panelCentral.add(jScrollPane1, BorderLayout.CENTER);

        // Panel inferior para enviar mensajes y archivos
        JPanel panelInferior = new JPanel(new BorderLayout(10, 10));
        panelInferior.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        JPanel panelMensaje = new JPanel(new BorderLayout(5, 5));
        jLabel2 = new JLabel("Mensaje:");
        mensajeTxt = new JTextField();
        btEnviar = new JButton("Enviar Mensaje");
        btEnviar.addActionListener(e -> enviarMensaje());

        panelMensaje.add(jLabel2, BorderLayout.NORTH);
        panelMensaje.add(mensajeTxt, BorderLayout.CENTER);
        panelMensaje.add(btEnviar, BorderLayout.EAST);

        btEnviarArchivo = new JButton("Enviar Archivo");
        btEnviarArchivo.addActionListener(e -> seleccionarArchivo());

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelBotones.add(btEnviarArchivo);

        panelInferior.add(panelMensaje, BorderLayout.CENTER);
        panelInferior.add(panelBotones, BorderLayout.SOUTH);

        // Agregar todos los paneles al frame principal
        getContentPane().add(panelSuperior, BorderLayout.NORTH);
        getContentPane().add(panelCentral, BorderLayout.CENTER);
        getContentPane().add(panelInferior, BorderLayout.SOUTH);

        // Configurar tamaño y posición
        setSize(600, 500);
        setLocationRelativeTo(null);
    }


    private void conectarServidor() {
        try {
            canal = new DatagramSocket();
            String mensajeConexion = "CONEXION:" + nombreUsuario;
            byte[] datos = Datagrama.serializarObjeto(mensajeConexion);
            DatagramPacket paquete = new DatagramPacket(datos, datos.length, InetAddress.getByName("127.0.0.1"), PORT);
            canal.send(paquete);

            iniciarEscucha();
            btConectar.setEnabled(false);
            btEnviar.setEnabled(true);
            btEnviarArchivo.setEnabled(true);
            mensajesTxt.append("Conectado al servidor...\n");

        } catch (IOException ex) {
            Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this, "Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void iniciarEscucha() {
        escuchando = true;
        new Thread(() -> {
            byte[] buffer = new byte[65507]; // Tamaño máximo UDP
            while (escuchando) {
                try {
                    DatagramPacket paquete = new DatagramPacket(buffer, buffer.length);
                    canal.receive(paquete);

                    procesarPaquete(paquete);

                } catch (IOException ex) {
                    if (escuchando) {
                        Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
            }
        }).start();
    }

    private void procesarPaquete(DatagramPacket paquete) {
        try {
            Object objeto = Datagrama.deserializarObjeto(paquete.getData());

            if (objeto instanceof String) {
                String mensaje = (String) objeto;
                if (mensaje.startsWith("CLIENTES:")) {
                    actualizarListaClientes(mensaje.substring(9));
                } else if (mensaje.startsWith("MENSAJE:")) {
                    // Procesar mensaje de texto
                    String[] partes = mensaje.split(":", 4);
                    if (partes.length == 4) {
                        String remitente = partes[1];
                        String destinatario = partes[2];
                        String contenido = partes[3];

                        if (destinatario.equals(nombreUsuario)) {
                            mensajesTxt.append(remitente + " dice: " + contenido + "\n");
                        }
                    }
                } else {
                    mensajesTxt.append("Servidor: " + mensaje + "\n");
                }
            } else if (objeto instanceof ArchivosInfo) {
                ArchivosInfo fileInfo = (ArchivosInfo) objeto;
                recibirArchivo(fileInfo);
            }

        } catch (Exception ex) {
            Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private void actualizarListaClientes(String lista) {
        SwingUtilities.invokeLater(() -> {
            String[] clientes = lista.split(",");
            clientesList.setListData(clientes);
            mensajesTxt.append("Lista de clientes actualizada: " + lista + "\n");
        });
    }

    private void seleccionarArchivo() {
        String destinatario = (String) clientesList.getSelectedValue();
        if (destinatario == null || destinatario.equals(nombreUsuario)) {
            JOptionPane.showMessageDialog(this, "Seleccione un destinatario válido de la lista");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        int resultado = fileChooser.showOpenDialog(this);

        if (resultado == JFileChooser.APPROVE_OPTION) {
            File archivo = fileChooser.getSelectedFile();
            enviarArchivo(archivo, destinatario);
        }
    }

    private void enviarArchivo(File archivo, String destinatario) {
        new Thread(() -> {
            try {
                FileInputStream fis = new FileInputStream(archivo);
                byte[] buffer = new byte[60000];
                int bytesLeidos;
                int numeroPaquete = 0;

                long tamañoArchivo = archivo.length();
                int totalPaquetes = (int) Math.ceil((double) tamañoArchivo / buffer.length);

                mensajesTxt.append("Enviando archivo: " + archivo.getName() + " (" + tamañoArchivo + " bytes)\n");

                while ((bytesLeidos = fis.read(buffer)) != -1) {
                    byte[] datosPaquete = new byte[bytesLeidos];
                    System.arraycopy(buffer, 0, datosPaquete, 0, bytesLeidos);

                    ArchivosInfo fileInfo = new ArchivosInfo(
                            archivo.getName(),
                            tamañoArchivo,
                            destinatario,
                            nombreUsuario,
                            datosPaquete,
                            numeroPaquete++,
                            totalPaquetes
                    );

                    byte[] datosSerializados = Datagrama.serializarObjeto(fileInfo);
                    DatagramPacket paquete = Datagrama.crearDatag("127.0.0.1", PORT, datosSerializados);
                    canal.send(paquete);

                    // Mostrar progreso
                    if (numeroPaquete % 10 == 0) {
                        int progreso = (int) ((numeroPaquete * 100.0) / totalPaquetes);
                        mensajesTxt.append("Progreso: " + progreso + "%\n");
                    }

                    Thread.sleep(10);
                }

                fis.close();
                mensajesTxt.append("Archivo " + archivo.getName() + " enviado completamente\n");

            } catch (Exception ex) {
                Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
                mensajesTxt.append("Error al enviar archivo: " + ex.getMessage() + "\n");
            }
        }).start();
    }

    private Map<String, FileOutputStream> archivosRecibiendo = new HashMap<>();
    private File directorioDescarga = null;

    private void recibirArchivo(ArchivosInfo fileInfo) {
        try {
            if (fileInfo.getNumeroPaquete() == 0) {
                // Preguntar dónde guardar solo si es el primer paquete
                if (directorioDescarga == null) {
                    directorioDescarga = obtenerDirectorioDescarga();
                    if (directorioDescarga == null) {
                        mensajesTxt.append("No se seleccionó directorio. Cancelando recepción de archivo.\n");
                        return;
                    }

                    // Crear el directorio si no existe
                    if (!directorioDescarga.exists()) {
                        directorioDescarga.mkdirs();
                    }

                    mensajesTxt.append("Archivos se guardarán en: " + directorioDescarga.getAbsolutePath() + "\n");
                }

                File archivo = new File(directorioDescarga, fileInfo.getNombreArchivo());

                // Verificar si el archivo ya existe y preguntar si quiere sobrescribir
                if (archivo.exists()) {
                    int opcion = JOptionPane.showConfirmDialog(
                            this,
                            "El archivo '" + fileInfo.getNombreArchivo() + "' ya existe.\n¿Desea sobrescribirlo?",
                            "Archivo existente",
                            JOptionPane.YES_NO_OPTION
                    );

                    if (opcion != JOptionPane.YES_OPTION) {
                        mensajesTxt.append("Recepción de archivo cancelada por el usuario.\n");
                        return;
                    }
                }

                FileOutputStream fos = new FileOutputStream(archivo);
                archivosRecibiendo.put(fileInfo.getRemitente() + "_" + fileInfo.getNombreArchivo(), fos);

                mensajesTxt.append("Recibiendo archivo: " + fileInfo.getNombreArchivo() +
                        " de " + fileInfo.getRemitente() + "\n");
            }

            String clave = fileInfo.getRemitente() + "_" + fileInfo.getNombreArchivo();
            FileOutputStream fos = archivosRecibiendo.get(clave);
            if (fos != null) {
                fos.write(fileInfo.getDatos());
            }

            if (fileInfo.getNumeroPaquete() == fileInfo.getTotalPaquetes() - 1) {
                FileOutputStream fosFinal = archivosRecibiendo.remove(clave);
                if (fosFinal != null) {
                    fosFinal.close();
                }
                mensajesTxt.append("Archivo " + fileInfo.getNombreArchivo() + " recibido completamente\n");

                // Mostrar mensaje de éxito con la ubicación
                JOptionPane.showMessageDialog(
                        this,
                        "Archivo '" + fileInfo.getNombreArchivo() + "' guardado en:\n" +
                                directorioDescarga.getAbsolutePath(),
                        "Archivo recibido",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }

        } catch (IOException ex) {
            Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
            mensajesTxt.append("Error al recibir archivo: " + ex.getMessage() + "\n");
        }
    }

    private void enviarMensaje() {
        String mensaje = mensajeTxt.getText().trim();
        if (mensaje.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay mensaje para enviar");
            return;
        }

        String destinatario = (String) clientesList.getSelectedValue();
        if (destinatario == null || destinatario.equals(nombreUsuario)) {
            JOptionPane.showMessageDialog(this, "Seleccione un destinatario válido de la lista");
            return;
        }

        try {
            String mensajeCompleto = "MENSAJE:" + nombreUsuario + ":" + destinatario + ":" + mensaje;

            // Serializar el mensaje
            byte[] datosSerializados = Datagrama.serializarObjeto(mensajeCompleto);
            DatagramPacket mensajeDG = new DatagramPacket(
                    datosSerializados,
                    datosSerializados.length,
                    InetAddress.getByName("127.0.0.1"),
                    PORT
            );

            canal.send(mensajeDG);
            mensajesTxt.append("Tú para " + destinatario + ": " + mensaje + "\n");
            mensajeTxt.setText("");

        } catch (IOException ex) {
            Logger.getLogger(PrincipalCli.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this, "Error al enviar mensaje: " + ex.getMessage());
        }
    }

    private File obtenerDirectorioDescarga() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Seleccionar carpeta para guardar archivos recibidos");
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fileChooser.setAcceptAllFileFilterUsed(false);

        int resultado = fileChooser.showSaveDialog(this);

        if (resultado == JFileChooser.APPROVE_OPTION) {
            return fileChooser.getSelectedFile();
        }
        return null;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            PrincipalCli cliente = new PrincipalCli();
            cliente.setVisible(true);
        });
    }

}
