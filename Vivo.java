package com.cafetecnologico.estudio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gemini en vivo para encontrar objetos (versión 2.15, experimental): se le envían fotos de la
 * cámara y responde hablando.
 */
final class Vivo {

    /** Los avisos llegan en otro hilo. */
    interface Oyente {
        void lista(String modelo);

        void dijo(String texto);

        void fin(String motivo);
    }

    /** Se prueban en este orden hasta que uno acepte la clave. */
    private static final String[] MODELOS = {"gemini-4-live", "gemini-live-1", "gemini-3.8-live"};
    private static final String HOST = "generativelanguage.googleapis.com";
    private static final String RUTA = "/ws/google.ai.generativelanguage.v1beta."
            + "GenerativeService.BidiGenerateContent?key=";
    private static final int HZ = 24000;

    private final Oyente oyente;
    private final ExecutorService envios = Executors.newSingleThreadExecutor();
    private final ExecutorService voz = Executors.newSingleThreadExecutor();
    private volatile Enchufe enchufe;
    private volatile AudioTrack pista;
    private volatile boolean cerrado = false;
    private volatile boolean listo = false;
    private volatile long preguntado = 0; // 0 si no hay una pregunta sin terminar de responder
    private volatile long finVoz = 0; // cuándo termina de sonar lo que ya llegó

    Vivo(Oyente o) {
        oyente = o;
    }

    void abrir(final String clave, final String buscado) {
        new Thread(() -> conversar(clave, buscado)).start();
    }

    /** Verdadero si ya se puede enviar otra foto: conectado, sin respuesta pendiente y en silencio. */
    boolean libre() {
        long ahora = System.currentTimeMillis();
        return listo && !cerrado && ahora > finVoz + 1200
                && (preguntado == 0 || ahora - preguntado > 15000);
    }

    void mirar(final byte[] jpg) {
        if (cerrado || envios.isShutdown()) return;
        preguntado = System.currentTimeMillis();
        ejecutar(envios, () -> {
            Enchufe e = enchufe;
            if (e == null || cerrado) return;
            try {
                e.enviar(new JSONObject().put("realtimeInput", new JSONObject().put("video",
                        new JSONObject().put("mimeType", "image/jpeg")
                                .put("data", Base64.getEncoder().encodeToString(jpg)))).toString());
                e.enviar(new JSONObject().put("realtimeInput", new JSONObject()
                        .put("text", "Mira la imagen de ahora. ¿Lo ves?")).toString());
            } catch (Exception ex) {
                terminar("Se cortó la conexión al enviar la imagen.");
            }
        });
    }

    /** Si la conversación se cierra justo ahora, lo pendiente se descarta. */
    private static void ejecutar(ExecutorService en, Runnable que) {
        try {
            en.execute(que);
        } catch (java.util.concurrent.RejectedExecutionException ignorada) {
            // ya se cerró
        }
    }

    void cerrar() {
        if (cerrado) return;
        cerrado = true;
        final Enchufe e = enchufe;
        final AudioTrack p = pista;
        if (p != null) {
            try {
                p.pause();
                p.flush();
            } catch (Exception ignorada) {
                // nada
            }
        }
        // Cerrar la red no se puede hacer en el hilo de la pantalla.
        new Thread(() -> {
            if (e != null) e.cerrar();
        }).start();
        envios.shutdown();
        voz.execute(() -> {
            if (pista != null) {
                pista.release();
                pista = null;
            }
        });
        voz.shutdown();
    }

    private void terminar(String motivo) {
        if (cerrado) return;
        cerrar();
        oyente.fin(motivo);
    }

    private static String sistema(String buscado) {
        return "Ayudas a una persona ciega a encontrar un objeto con la cámara de su teléfono. Busca: "
                + buscado + ". Cada vez recibes una foto de lo que ve la cámara. Responde en español, "
                + "en una sola frase muy corta. Si lo ves, dilo y di dónde está respecto a la imagen "
                + "(izquierda, derecha, arriba, abajo o al centro) y hacia dónde mover el teléfono; si "
                + "parece cerca o lejos, dilo. Si no lo ves, dilo en pocas palabras y sugiere hacia "
                + "dónde mirar. Nunca afirmes que está si no lo ves con claridad. No des indicaciones "
                + "para caminar ni asegures que algo es seguro.";
    }

    private void conversar(String clave, String buscado) {
        String ultimo = "";
        try {
            String ruta = RUTA + URLEncoder.encode(clave, "UTF-8");
            for (String modelo : MODELOS) {
                if (cerrado) return;
                Enchufe e = Enchufe.seguro(HOST, ruta, 15000);
                enchufe = e;
                try {
                    JSONObject s = new JSONObject();
                    s.put("model", "models/" + modelo);
                    s.put("generationConfig", new JSONObject()
                            .put("responseModalities", new JSONArray().put("AUDIO")));
                    s.put("systemInstruction", new JSONObject().put("parts",
                            new JSONArray().put(new JSONObject().put("text", sistema(buscado)))));
                    s.put("outputAudioTranscription", new JSONObject());
                    e.enviar(new JSONObject().put("setup", s).toString());
                    while (!new JSONObject(e.recibir()).has("setupComplete")) {
                        // se espera la confirmación
                    }
                } catch (Enchufe.Cerrado no) {
                    // Este modelo no aceptó: se guarda el motivo y se prueba el siguiente.
                    ultimo = modelo + ": " + no.getMessage();
                    Registro.evento("Gemini en vivo no aceptó " + ultimo);
                    e.cerrar();
                    continue;
                }
                if (cerrado) {
                    e.cerrar();
                    return;
                }
                e.espera(60000);
                listo = true;
                oyente.lista(modelo);
                escuchar(e);
                return;
            }
            terminar("Ningún modelo en vivo aceptó la conexión con tu clave. " + ultimo);
        } catch (Enchufe.Cerrado e) {
            terminar("Google cerró la conversación. " + e.getMessage());
        } catch (Exception e) {
            // El mensaje original puede traer la dirección con la clave: no se muestra.
            Registro.evento("Gemini en vivo falló: " + e.getClass().getSimpleName());
            terminar("No pude mantener la conexión con Gemini. Revisa tu internet.");
        }
    }

    private void escuchar(Enchufe e) throws Exception {
        StringBuilder dicho = new StringBuilder();
        while (!cerrado) {
            JSONObject m = new JSONObject(e.recibir());
            if (m.has("goAway")) {
                terminar("Google terminó la sesión por tiempo.");
                return;
            }
            JSONObject c = m.optJSONObject("serverContent");
            if (c == null) continue;
            JSONObject t = c.optJSONObject("modelTurn");
            JSONArray partes = t == null ? null : t.optJSONArray("parts");
            for (int i = 0; partes != null && i < partes.length(); i++) {
                JSONObject d = partes.getJSONObject(i).optJSONObject("inlineData");
                if (d != null) sonar(Base64.getMimeDecoder().decode(d.optString("data")));
            }
            JSONObject tr = c.optJSONObject("outputTranscription");
            if (tr != null) dicho.append(tr.optString("text"));
            if (c.optBoolean("turnComplete")) {
                preguntado = 0;
                if (dicho.length() > 0) oyente.dijo(dicho.toString().trim());
                dicho.setLength(0);
            }
        }
    }

    private void sonar(final byte[] pcm) {
        if (cerrado || voz.isShutdown() || pcm.length < 2) return;
        long ahora = System.currentTimeMillis();
        finVoz = Math.max(ahora, finVoz) + pcm.length * 1000L / (HZ * 2);
        ejecutar(voz, () -> {
            if (cerrado) return;
            try {
                if (pista == null) {
                    pista = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(HZ)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                            .setBufferSizeInBytes(HZ * 2)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build();
                    pista.play();
                }
                pista.write(pcm, 0, pcm.length);
            } catch (Exception e) {
                Registro.error("la voz de Gemini en vivo", e);
            }
        });
    }
}
