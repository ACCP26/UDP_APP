package dto;

import java.io.Serializable;

public class ArchivosInfo implements Serializable{

    private String nombreArchivo;
    private long tamañoArchivo;
    private String destinatario;
    private String remitente;
    private byte[] datos;
    private int numeroPaquete;
    private int totalPaquetes;

    public ArchivosInfo(String nombreArchivo, long tamañoArchivo, String destinatario,
                    String remitente, byte[] datos, int numeroPaquete, int totalPaquetes) {
        this.nombreArchivo = nombreArchivo;
        this.tamañoArchivo = tamañoArchivo;
        this.destinatario = destinatario;
        this.remitente = remitente;
        this.datos = datos;
        this.numeroPaquete = numeroPaquete;
        this.totalPaquetes = totalPaquetes;
    }

    public String getNombreArchivo() { return nombreArchivo; }
    public long getTamañoArchivo() { return tamañoArchivo; }
    public String getDestinatario() { return destinatario; }
    public String getRemitente() { return remitente; }
    public byte[] getDatos() { return datos; }
    public int getNumeroPaquete() { return numeroPaquete; }
    public int getTotalPaquetes() { return totalPaquetes; }
}
