package com.cafetecnologico.estudio;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.security.MessageDigest;
import java.util.Collections;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

/**
 * FUNCIÓN EXPERIMENTAL (versión 2.11): separar una canción en voz, batería, bajo y otros, dentro
 * del teléfono, con el modelo SCNet (licencia MIT, de starrytong; conversión ONNX de audiojs).
 */
final class Separar {

    static final String MODELO_URL =
            "https://huggingface.co/audiojs/scnet/resolve/main/scnet.int8.onnx";
    static final long MODELO_BYTES = 12_900_277L;
    private static final String MODELO_SHA =
            "98228931494151762a1c4ab1ec7899a894b1f81fd4a509921a9d2f9bacc50845";

    /** Nombres de las pistas que se entregan, en este orden. */
    static final String[] PISTAS = {"Voz", "Sin voz", "Bateria", "Bajo", "Otros instrumentos"};

    // Medidas fijas del modelo.
    private static final int N = 4096;
    private static final int SALTO = 1024;
    private static final int BINS = N / 2 + 1;
    private static final int CUADROS = 476;
    static final int TROZO = 485_100; // 11 segundos a 44100
    private static final int RELLENADO = (CUADROS - 1) * SALTO;
    private static final int PASO = TROZO / 2;

    /** Lo que hace el modelo con un trozo: espectro [4][bins][cuadros] a [16][bins][cuadros]. */
    interface Red {
        FloatBuffer correr(FloatBuffer mezcla) throws Exception;
    }

    static File archivoModelo(File carpeta) {
        return new File(carpeta, "scnet.int8.onnx");
    }

    static boolean hayModelo(File carpeta) {
        return archivoModelo(carpeta).length() == MODELO_BYTES;
    }

    static void descargar(File carpeta, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) {
            throw new Exception("No pude crear la carpeta del modelo.");
        }
        File parte = new File(carpeta, "scnet.parte");
        HttpURLConnection c = (HttpURLConnection) new URL(MODELO_URL).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        try {
            int codigo = c.getResponseCode();
            if (codigo != 200) {
                throw new Exception("No pude descargar el modelo (código " + codigo + ").");
            }
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            try (InputStream in = c.getInputStream();
                    OutputStream os = new FileOutputStream(parte)) {
                byte[] buf = new byte[1 << 16];
                long hecho = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (can.si()) throw new Audio.Cancelacion();
                    os.write(buf, 0, n);
                    sha.update(buf, 0, n);
                    hecho += n;
                    prog.porcentaje((int) Math.min(99, hecho * 100 / MODELO_BYTES));
                }
            }
            StringBuilder h = new StringBuilder();
            for (byte b : sha.digest()) h.append(String.format("%02x", b & 0xff));
            if (!MODELO_SHA.contentEquals(h)) {
                throw new Exception("El modelo llegó incompleto o distinto. Inténtalo de nuevo.");
            }
            if (!parte.renameTo(archivoModelo(carpeta))) {
                throw new Exception("No pude guardar el modelo. Revisa el espacio del teléfono.");
            }
            prog.porcentaje(100);
        } finally {
            parte.delete();
            c.disconnect();
        }
    }

    /** Separa el PCM (44100, estéreo, 16 bits) en los cinco archivos PCM de salida. */
    static void separar(File modelo, File pcm, File[] salidas, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        final OrtEnvironment env = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions op = new OrtSession.SessionOptions()) {
            op.setIntraOpNumThreads(Math.max(1,
                    Math.min(4, Runtime.getRuntime().availableProcessors())));
            // Sin reserva permanente de memoria: ayuda en teléfonos modestos.
            op.setCPUArenaAllocator(false);
            op.setMemoryPatternOptimization(false);
            try (OrtSession sesion = env.createSession(modelo.getPath(), op)) {
                final OrtSession.Result[] anterior = new OrtSession.Result[1];
                try {
                    procesar(pcm, salidas, mezcla -> {
                        if (anterior[0] != null) anterior[0].close();
                        try (OnnxTensor t = OnnxTensor.createTensor(env, mezcla,
                                new long[] {1, 4, BINS, CUADROS})) {
                            anterior[0] = sesion.run(Collections.singletonMap("mix_spec", t));
                        }
                        return ((OnnxTensor) anterior[0].get(0)).getFloatBuffer();
                    }, prog, can);
                } finally {
                    if (anterior[0] != null) anterior[0].close();
                }
            }
        }
    }

    /** Todo lo que rodea al modelo: cortar en trozos, pasar a espectro, volver y unir. */
    static void procesar(File pcm, File[] salidas, Red red, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        long marcos = pcm.length() / 4;
        if (marcos < N) throw new Exception("El audio es demasiado corto.");
        int total = (int) marcos;

        // Volumen medio y variación de toda la canción, como pide el modelo.
        double suma = 0, cuadrados = 0;
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(pcm), 1 << 16))) {
            for (int i = 0; i < total; i++) {
                double m = (muestra(in) + muestra(in)) / 2.0;
                suma += m;
                cuadrados += m * m;
            }
        }
        double media = suma / total;
        double des = Math.sqrt(Math.max(0, cuadrados / total - media * media));
        if (des < 1e-6) des = 1;

        float[][][] acumulado = new float[4][2][TROZO];
        float[] peso = new float[TROZO];
        float[][] onda = new float[2][TROZO];
        float[] ventana = new float[TROZO];
        FloatBuffer espectro = ByteBuffer.allocateDirect(4 * 4 * BINS * CUADROS)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        Fft fft = new Fft(N);
        int trozos = (total + PASO - 1) / PASO;
        OutputStream[] os = new OutputStream[salidas.length];
        try (RandomAccessFile raf = new RandomAccessFile(pcm, "r")) {
            for (int s = 0; s < os.length; s++) {
                os[s] = new BufferedOutputStream(new FileOutputStream(salidas[s]), 1 << 16);
            }
            byte[] bytes = new byte[TROZO * 4];
            for (int t = 0; t < trozos; t++) {
                if (can.si()) throw new Audio.Cancelacion();
                prog.porcentaje((int) (t * 100L / trozos));
                long inicio = (long) t * PASO;
                int largo = (int) Math.min(TROZO, total - inicio);
                raf.seek(inicio * 4);
                raf.readFully(bytes, 0, largo * 4);
                ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; i < largo; i++) {
                    for (int c = 0; c < 2; c++) {
                        onda[c][i] = (float) ((b.getShort(i * 4 + c * 2) / 32768.0 - media) / des);
                    }
                }
                // Lo que falta del último trozo se completa como en el programa original.
                for (int c = 0; c < 2; c++) {
                    for (int i = largo; i < TROZO; i++) {
                        onda[c][i] = largo > TROZO / 2 ? onda[c][2 * largo - 2 - i] : 0f;
                    }
                }
                for (int c = 0; c < 2; c++) stft(fft, onda[c], espectro, c * 2);
                espectro.rewind();
                FloatBuffer pistas = red.correr(espectro);
                if (can.si()) throw new Audio.Cancelacion();

                boolean primero = t == 0;
                boolean ultimo = t == trozos - 1;
                int fundido = TROZO / 10;
                for (int i = 0; i < TROZO; i++) {
                    float w = 1f;
                    if (!primero && i < fundido) w = (i + 0.5f) / fundido;
                    if (!ultimo && i >= TROZO - fundido) w = (TROZO - i - 0.5f) / fundido;
                    ventana[i] = w;
                }
                for (int s = 0; s < 4; s++) {
                    for (int c = 0; c < 2; c++) {
                        float[] y = istft(fft, pistas, (s * 4 + c * 2) * BINS * CUADROS);
                        for (int i = 0; i < largo; i++) acumulado[s][c][i] += y[i] * ventana[i];
                    }
                }
                for (int i = 0; i < largo; i++) peso[i] += ventana[i];

                // Lo que ya no recibirá más trozos se escribe.
                int listos = ultimo ? largo : PASO;
                for (int i = 0; i < listos; i++) {
                    for (int c = 0; c < 2; c++) {
                        double original = b.getShort(i * 4 + c * 2) / 32768.0;
                        double[] v = new double[4];
                        for (int s = 0; s < 4; s++) v[s] = acumulado[s][c][i] / peso[i] * des + media;
                        // El modelo entrega batería, bajo, otros y voz.
                        escribir(os[0], v[3]);
                        escribir(os[1], original - v[3]);
                        escribir(os[2], v[0]);
                        escribir(os[3], v[1]);
                        escribir(os[4], v[2]);
                    }
                }
                for (int s = 0; s < 4; s++) {
                    for (int c = 0; c < 2; c++) correr(acumulado[s][c], listos);
                }
                correr(peso, listos);
            }
            prog.porcentaje(100);
        } finally {
            for (OutputStream o : os) {
                if (o != null) o.close();
            }
        }
    }

    private static void correr(float[] a, int n) {
        System.arraycopy(a, n, a, 0, a.length - n);
        java.util.Arrays.fill(a, a.length - n, a.length, 0f);
    }

    private static double muestra(DataInputStream in) throws IOException {
        int bajo = in.readUnsignedByte();
        int alto = in.readByte();
        return ((alto << 8) | bajo) / 32768.0;
    }

    private static void escribir(OutputStream os, double v) throws IOException {
        int x = (int) Math.round(v * 32768.0);
        x = Math.max(-32768, Math.min(32767, x));
        os.write(x);
        os.write(x >> 8);
    }

    /** Espectro de un canal; deja la parte real en el plano dado y la imaginaria en el siguiente. */
    static void stft(Fft fft, float[] x, FloatBuffer sal, int plano) {
        double escala = 1.0 / Math.sqrt(N);
        double[] re = new double[N], im = new double[N];
        for (int t = 0; t < CUADROS; t++) {
            for (int i = 0; i < N; i++) {
                int p = t * SALTO + i - N / 2;
                if (p < 0) p = -p;
                if (p >= RELLENADO) p = 2 * RELLENADO - 2 - p;
                re[i] = p < x.length ? x[p] : 0;
                im[i] = 0;
            }
            fft.correr(re, im, false);
            for (int f = 0; f < BINS; f++) {
                sal.put(plano * BINS * CUADROS + f * CUADROS + t, (float) (re[f] * escala));
                sal.put((plano + 1) * BINS * CUADROS + f * CUADROS + t, (float) (im[f] * escala));
            }
        }
    }

    /** De espectro a sonido: la parte real empieza en base y la imaginaria en el plano siguiente. */
    static float[] istft(Fft fft, FloatBuffer esp, int base) {
        int largo = (CUADROS - 1) * SALTO + N;
        float[] y = new float[largo];
        int[] cuantos = new int[largo];
        double escala = Math.sqrt(N) / N;
        double[] re = new double[N], im = new double[N];
        for (int t = 0; t < CUADROS; t++) {
            for (int f = 0; f < BINS; f++) {
                re[f] = esp.get(base + f * CUADROS + t);
                im[f] = esp.get(base + BINS * CUADROS + f * CUADROS + t);
            }
            im[0] = 0;
            im[N / 2] = 0;
            for (int f = 1; f < N / 2; f++) {
                re[N - f] = re[f];
                im[N - f] = -im[f];
            }
            fft.correr(re, im, true);
            int ini = t * SALTO;
            for (int i = 0; i < N; i++) {
                y[ini + i] += (float) (re[i] * escala);
                cuantos[ini + i]++;
            }
        }
        float[] sal = new float[TROZO];
        for (int i = 0; i < TROZO; i++) sal[i] = y[i + N / 2] / cuantos[i + N / 2];
        return sal;
    }

    /** Transformada rápida de Fourier; el tamaño es potencia de dos. */
    static final class Fft {
        private final int n;
        private final double[] cos, sen;

        Fft(int n) {
            this.n = n;
            cos = new double[n / 2];
            sen = new double[n / 2];
            for (int i = 0; i < n / 2; i++) {
                cos[i] = Math.cos(2 * Math.PI * i / n);
                sen[i] = Math.sin(2 * Math.PI * i / n);
            }
        }

        void correr(double[] re, double[] im, boolean inversa) {
            for (int i = 1, j = 0; i < n; i++) {
                int bit = n >> 1;
                for (; (j & bit) != 0; bit >>= 1) j ^= bit;
                j |= bit;
                if (i < j) {
                    double t = re[i]; re[i] = re[j]; re[j] = t;
                    t = im[i]; im[i] = im[j]; im[j] = t;
                }
            }
            for (int tam = 2; tam <= n; tam <<= 1) {
                int medio = tam / 2, salto = n / tam;
                for (int i = 0; i < n; i += tam) {
                    for (int k = 0; k < medio; k++) {
                        double wr = cos[k * salto];
                        double wi = inversa ? sen[k * salto] : -sen[k * salto];
                        int a = i + k, b = a + medio;
                        double xr = re[b] * wr - im[b] * wi;
                        double xi = re[b] * wi + im[b] * wr;
                        re[b] = re[a] - xr;
                        im[b] = im[a] - xi;
                        re[a] += xr;
                        im[a] += xi;
                    }
                }
            }
        }
    }
}
