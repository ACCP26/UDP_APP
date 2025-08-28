package dto;

import java.io.*;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Datagrama {

    public static DatagramPacket crearDatag(String ip, int puerto, String mensaje){
        try {
            InetAddress direccion = InetAddress.getByName(ip);
            byte[] mensajeB = mensaje.getBytes();
            DatagramPacket paquete = new DatagramPacket(mensajeB, mensajeB.length, direccion,puerto);

            return paquete;

        }catch (UnknownHostException ex){
            Logger.getLogger(Datagrama.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }

    public static DatagramPacket crearDatag(String ip, int puerto, byte[] datos){
        try{
            InetAddress direccion = InetAddress.getByName(ip);
            DatagramPacket paquete = new DatagramPacket(datos, datos.length, direccion, puerto);

            return paquete;

        }catch (UnknownHostException ex){
            Logger.getLogger(Datagrama.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }

    public static byte[] serializarObjeto(Object objeto) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(objeto);
        oos.flush();
        return baos.toByteArray();
    }

    public static Object deserializarObjeto(byte[] datos) throws IOException, ClassNotFoundException {
        ByteArrayInputStream bais = new ByteArrayInputStream(datos);
        ObjectInputStream ois = new ObjectInputStream(bais);
        return ois.readObject();
    }
}
