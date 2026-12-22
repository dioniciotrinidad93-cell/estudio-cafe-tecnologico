package com.cafetecnologico.estudio;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

/**
 * Afinador de guitarra (versión 2.12, sugerencia de la comunidad). Escucha el micrófono y calcula la
 * frecuencia de la nota que suena con el método YIN, todo dentro del teléfono. No guarda nada.
 */
final class Afinador {

    /** Las seis cuerdas, de la sexta (la más grave) a la primera. */
    static final double[] FRECUENCIAS = {82.41, 110.00, 146.83, 196.00, 246.94, 329.63};
    static final String[] CUERDAS = {"sexta cuerda, Mi grave", "quinta cuerda, La",
        "cuarta cuerda, Re", "tercera cuerda, Sol", "segunda cuerda, Si", "primera cuerda, Mi agudo"};

    private static final int VENTANA = 4096;

    /** Recibe cada lectura, desde el hilo del micrófono. hz es 0 cuando no hay una nota clara. */
    interface Oyente {
        void nota(double hz);

        void fallo(String mensaje);
    }

    private volatile boolean activo = false;
    private Thread hilo;

    void iniciar(final Oyente oyente) throws Exception {
        detener();
        int min = AudioRecord.getMinBufferSize(Audio.HZ, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        final AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.MIC, Audio.HZ,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                Math.max(min, VENTANA * 4));
        if (r.getState() != AudioRecord.STATE_INITIALIZED) {
            r.release();
            throw new Exception("No pude usar el micrófono. Puede que otra aplicación lo esté usando.");
        }
        r.startRecording();
        activo = true;
        hilo = new Thread(() -> {
            short[] ventana = new short[VENTANA * 2];
            short[] nuevo = new short[VENTANA];
            int llenos = 0;
            try {
                while (activo) {
                    int leidos = 0;
                    while (activo && leidos < VENTANA) {
                        int n = r.read(nuevo, leidos, VENTANA - leidos);
                        if (n <= 0) {
                            if (activo) oyente.fallo("El micrófono dejó de funcionar.");
                            return;
                        }
                        leidos += n;
                    }
                    if (!activo) break;
                    System.arraycopy(ventana, VENTANA, ventana, 0, VENTANA);
                    System.arraycopy(nuevo, 0, ventana, VENTANA, VENTANA);
                    llenos = Math.min(2, llenos + 1);
                    if (llenos == 2) oyente.nota(frecuencia(ventana, Audio.HZ));
                }
            } finally {
                try {
                    r.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                r.release();
            }
        });
        hilo.start();
    }

    void detener() {
        activo = false;
        if (hilo != null) {
            try {
                hilo.join(1000);
            } catch (InterruptedException ignorada) {
                // nada
            }
            hilo = null;
        }
    }

    boolean activo() {
        return activo;
    }

    /** La frecuencia fundamental entre 65 y 420 Hz (método YIN), o 0 si no hay una nota clara. */
    static double frecuencia(short[] x, int hz) {
        int tauMax = hz / 65;
        int tauMin = hz / 420;
        int n = x.length - tauMax;
        double energia = 0;
        for (int i = 0; i < x.length; i++) energia += (double) x[i] * x[i];
        if (Math.sqrt(energia / x.length) < 150) return 0; // casi silencio
        double[] d = new double[tauMax + 1];
        double suma = 0;
        d[0] = 1;
        for (int tau = 1; tau <= tauMax; tau++) {
            double s = 0;
            // Saltar de dos en dos muestras ahorra batería sin perder precisión para la guitarra.
            for (int i = 0; i < n; i += 2) {
                double v = x[i] - x[i + tau];
                s += v * v;
            }
            suma += s;
            d[tau] = suma > 0 ? s * tau / suma : 1;
        }
        for (int tau = tauMin; tau < tauMax; tau++) {
            if (d[tau] < 0.15) {
                while (tau + 1 < tauMax && d[tau + 1] < d[tau]) tau++;
                double a = d[tau - 1];
                double b = d[tau];
                double c = d[tau + 1];
                double den = a - 2 * b + c;
                double ajuste = den == 0 ? 0 : 0.5 * (a - c) / den;
                return hz / (tau + ajuste);
            }
        }
        return 0;
    }

    /** Distancia en centésimas de semitono: negativa si hz está por debajo de la referencia. */
    static double centesimas(double hz, double referencia) {
        return 1200 * Math.log(hz / referencia) / Math.log(2);
    }

    /** La cuerda cuya nota queda más cerca de hz. */
    static int cuerdaCercana(double hz) {
        int mejor = 0;
        for (int i = 1; i < FRECUENCIAS.length; i++) {
            if (Math.abs(centesimas(hz, FRECUENCIAS[i]))
                    < Math.abs(centesimas(hz, FRECUENCIAS[mejor]))) {
                mejor = i;
            }
        }
        return mejor;
    }
}
