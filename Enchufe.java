package com.cafetecnologico.estudio;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Una conexión WebSocket sencilla (versión 2.15), para hablar con Gemini en vivo sin añadir
 * librerías. Solo lo necesario: mensajes completos de texto, respuesta a los avisos y cierre.
 */
final class Enchufe {

    /** El otro lado cerró la conexión; el mensaje dice el motivo, si lo dio. */
    static final class Cerrado extends IOException {
        Cerrado(String motivo) {
            super(motivo);
        }
    }

    private static final int MAXIMO = 16 * 1024 * 1024;

    private final Socket socket;
    private final DataInputStream entrada;
    private final OutputStream salida;
    private final SecureRandom azar = new SecureRandom();

    /** Sobre un socket ya conectado: hace el saludo de WebSocket. */
    Enchufe(Socket s, String host, String ruta) throws IOException {
        socket = s;
        entrada = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        salida = s.getOutputStream();
        byte[] clave = new byte[16];
        azar.nextBytes(clave);
        String pedido = "GET " + ruta + " HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\n"
                + "Connection: Upgrade\r\nSec-WebSocket-Key: "
                + Base64.getEncoder().encodeToString(clave) + "\r\nSec-WebSocket-Version: 13\r\n\r\n";
        salida.write(pedido.getBytes(StandardCharsets.US_ASCII));
        salida.flush();
        String estado = linea(entrada);
        if (!estado.contains(" 101")) throw new Cerrado("El servidor respondió: " + estado);
        while (!linea(entrada).isEmpty()) {
            // las demás cabeceras no hacen falta
        }
    }

    /** Conexión segura, comprobando que el certificado sea del servidor pedido. */
    static Enchufe seguro(String host, String ruta, int esperaMs) throws IOException {
        Socket plano = new Socket();
        SSLSocket s = null;
        try {
            plano.connect(new InetSocketAddress(host, 443), esperaMs);
            plano.setSoTimeout(esperaMs);
            s = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                    .createSocket(plano, host, 443, true);
            SSLParameters p = s.getSSLParameters();
            p.setEndpointIdentificationAlgorithm("HTTPS");
            s.setSSLParameters(p);
            s.startHandshake();
            return new Enchufe(s, host, ruta);
        } catch (IOException e) {
            (s != null ? s : plano).close();
            throw e;
        }
    }

    void espera(int ms) throws IOException {
        socket.setSoTimeout(ms);
    }

    void enviar(String texto) throws IOException {
        trama(1, texto.getBytes(StandardCharsets.UTF_8));
    }

    /** El siguiente mensaje completo. Lanza Cerrado cuando el servidor termina la conversación. */
    String recibir() throws IOException {
        ByteArrayOutputStream junto = new ByteArrayOutputStream();
        while (true) {
            int a = entrada.readUnsignedByte();
            int b = entrada.readUnsignedByte();
            boolean fin = (a & 0x80) != 0;
            int tipo = a & 0x0F;
            long largo = b & 0x7F;
            if (largo == 126) largo = entrada.readUnsignedShort();
            else if (largo == 127) largo = entrada.readLong();
            if (largo < 0 || largo > MAXIMO || junto.size() + largo > MAXIMO) {
                throw new IOException("Mensaje demasiado grande.");
            }
            byte[] mascara = null;
            if ((b & 0x80) != 0) {
                mascara = new byte[4];
                entrada.readFully(mascara);
            }
            byte[] d = new byte[(int) largo];
            entrada.readFully(d);
            if (mascara != null) {
                for (int i = 0; i < d.length; i++) d[i] ^= mascara[i & 3];
            }
            if (tipo == 8) {
                String motivo = d.length > 2
                        ? new String(d, 2, d.length - 2, StandardCharsets.UTF_8) : "";
                throw new Cerrado(motivo);
            }
            if (tipo == 9) {
                trama(10, d);
                continue;
            }
            if (tipo == 10) continue;
            junto.write(d, 0, d.length);
            if (fin) return new String(junto.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private synchronized void trama(int tipo, byte[] d) throws IOException {
        ByteArrayOutputStream t = new ByteArrayOutputStream(d.length + 14);
        t.write(0x80 | tipo);
        if (d.length < 126) {
            t.write(0x80 | d.length);
        } else if (d.length < 65536) {
            t.write(0x80 | 126);
            t.write(d.length >> 8);
            t.write(d.length & 255);
        } else {
            t.write(0x80 | 127);
            for (int i = 7; i >= 0; i--) t.write((int) (((long) d.length >> (8 * i)) & 255));
        }
        byte[] mascara = new byte[4];
        azar.nextBytes(mascara);
        t.write(mascara, 0, 4);
        for (int i = 0; i < d.length; i++) t.write(d[i] ^ mascara[i & 3]);
        salida.write(t.toByteArray());
        salida.flush();
    }

    void cerrar() {
        try {
            socket.close();
        } catch (IOException ignorada) {
            // nada
        }
    }

    private static String linea(InputStream in) throws IOException {
        StringBuilder s = new StringBuilder();
        int c;
        while ((c = in.read()) != '\n') {
            if (c < 0) throw new Cerrado("La conexión se cortó al empezar.");
            if (c != '\r') s.append((char) c);
            if (s.length() > 8000) throw new IOException("Respuesta no válida.");
        }
        return s.toString();
    }
}
