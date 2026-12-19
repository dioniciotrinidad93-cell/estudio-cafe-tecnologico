package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.List;

/**
 * Edición de audio de la versión 1.1: unir audios, quitar un tramo y cambiar la velocidad. Sin
 * bibliotecas externas. Trabaja con los mismos archivos de trabajo que Audio (PCM de 16 bits,
 * estéreo, 44100 Hz), así que un audio largo nunca llena la memoria: se lee y se escribe por trozos.
 */
final class Edicion {

    private Edicion() {}

    private static final int B = Audio.BYTES_MARCO;

    /** La velocidad más lenta y la más rápida que se permiten. */
    static final double VEL_MIN = 0.25;
    static final double VEL_MAX = 4.0;

    // ---------- Pequeñas ayudas ----------

    private static final class Avance {
        private final Audio.Progreso prog;
        private final long total;
        private int ultimo = -1;

        Avance(Audio.Progreso prog, long total) {
            this.prog = prog;
            this.total = Math.max(1, total);
        }

        void hecho(long h) {
            if (prog == null) return;
            int pct = (int) Math.min(99, Math.max(0, h * 100 / total));
            if (pct != ultimo) {
                ultimo = pct;
                prog.porcentaje(pct);
            }
        }
    }

    private static void revisarCancelado(Audio.Cancelado can) throws Exception {
        if (can != null && can.si()) throw new Audio.Cancelacion();
    }

    private static void escribirSilencio(OutputStream os, long marcos) throws IOException {
        byte[] ceros = new byte[1 << 14];
        long faltan = marcos * B;
        while (faltan > 0) {
            int n = (int) Math.min(ceros.length, faltan);
            os.write(ceros, 0, n);
            faltan -= n;
        }
    }

    /** Copia los marcos [desde, hasta) de un archivo de trabajo al flujo de salida. */
    private static long copiar(File f, long desde, long hasta, OutputStream os, Avance av,
            long yaHecho, Audio.Cancelado can) throws Exception {
        long total = f.length() / B;
        long d = Math.max(0, Math.min(desde, total));
        long h = Math.max(d, Math.min(hasta, total));
        long falta = (h - d) * B;
        long hecho = yaHecho;
        if (falta <= 0) return hecho;
        byte[] buf = new byte[1 << 16];
        try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
            in.seek(d * B);
            while (falta > 0) {
                revisarCancelado(can);
                int n = in.read(buf, 0, (int) Math.min(buf.length, falta));
                if (n <= 0) break;
                os.write(buf, 0, n);
                falta -= n;
                hecho += n;
                if (av != null) av.hecho(hecho / B);
            }
        }
        return hecho;
    }

    // ---------- Unir audios ----------

    /** Lo más que se recorta de silencio en cada borde de una unión: 100 milisegundos. */
    private static final int BORDE_MAX = Audio.HZ / 10;
    /** Una muestra con menos fuerza que esto (unos -60 dB) cuenta como silencio. */
    private static final int BORDE_UMBRAL = 32;
    /** El cruce suave entre dos audios pegados: unos 6 milisegundos. */
    private static final int CRUCE_MAX = Audio.HZ * 6 / 1000;

    /** Lee n marcos estéreo desde el marco indicado; lo que no se pueda leer queda en cero. */
    private static short[] leerMarcos(File f, long desde, int n) throws IOException {
        short[] d = new short[Math.max(0, n) * 2];
        if (n <= 0) return d;
        try (Audio.Lector l = new Audio.Lector(f)) {
            l.buscar(desde);
            l.leer(d, 0, n);
        }
        return d;
    }

    /** Cuántos marcos de silencio hay al principio del audio, hasta un tope de 100 ms. */
    private static long silencioInicio(File f, long total) throws IOException {
        int tope = (int) Math.min(BORDE_MAX, total / 4);
        if (tope <= 0) return 0;
        short[] d = leerMarcos(f, 0, tope);
        for (int i = 0; i < tope; i++) {
            if (Math.abs((int) d[2 * i]) > BORDE_UMBRAL || Math.abs((int) d[2 * i + 1]) > BORDE_UMBRAL) {
                return i;
            }
        }
        return tope;
    }

    /** Cuántos marcos de silencio hay al final del audio, hasta un tope de 100 ms. */
    private static long silencioFinal(File f, long total) throws IOException {
        int tope = (int) Math.min(BORDE_MAX, total / 4);
        if (tope <= 0) return 0;
        short[] d = leerMarcos(f, total - tope, tope);
        for (int i = tope - 1; i >= 0; i--) {
            if (Math.abs((int) d[2 * i]) > BORDE_UMBRAL || Math.abs((int) d[2 * i + 1]) > BORDE_UMBRAL) {
                return tope - 1 - i;
            }
        }
        return tope;
    }

    /** Escribe el cruce suave: el final del primer audio baja mientras sube el principio del segundo. */
    private static void escribirCruce(OutputStream os, short[] a, short[] b, int x) throws IOException {
        byte[] bytes = new byte[x * B];
        for (int i = 0; i < x; i++) {
            double t = (i + 0.5) / x;
            double ga = Math.cos(t * Math.PI / 2);
            double gb = Math.sin(t * Math.PI / 2);
            for (int c = 0; c < 2; c++) {
                int v = (int) Math.round(a[2 * i + c] * ga + b[2 * i + c] * gb);
                if (v > 32767) v = 32767;
                if (v < -32768) v = -32768;
                bytes[i * B + 2 * c] = (byte) v;
                bytes[i * B + 2 * c + 1] = (byte) (v >> 8);
            }
        }
        os.write(bytes, 0, x * B);
    }

    /**
     * Une varios audios de trabajo, uno detrás de otro, en el orden de la lista. Entre uno y otro
     * puede haber una pausa de silencio, en segundos.
     *
     * <p>Versión 2.9: al decodificar MP3 o M4A queda un poquito de silencio al principio y al final de
     * cada audio (el relleno del códec), y al pegarlos se oía como un microcorte. Ahora, en cada unión
     * se quita ese silencio (hasta 100 ms por lado) y, si no hay pausa, los dos audios se cruzan unos
     * 6 ms para que no haya salto ni hueco. El principio del primer audio y el final del último no se
     * tocan.
     */
    static void unir(List<File> entradas, double pausaSeg, File salida, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        unir(entradas, pausaSeg, salida, prog, can, true);
    }

    /**
     * Igual que la anterior; con pulir en falso los audios se pegan tal cual, sin quitar silencio ni
     * cruzarlos (para cuando el audio tiene que seguir midiendo exactamente lo mismo, como en un video).
     */
    static void unir(List<File> entradas, double pausaSeg, File salida, Audio.Progreso prog,
            Audio.Cancelado can, boolean pulir) throws Exception {
        int cuantos = entradas.size();
        long total = 0;
        for (File f : entradas) total += f.length() / B;
        if (cuantos < 2) throw new Exception("Elige al menos dos audios.");
        if (total <= 0) throw new Exception("No hay audio que unir.");
        long pausa = Math.round(Math.max(0, pausaSeg) * Audio.HZ);
        long totalConPausas = total + pausa * (cuantos - 1);
        Avance av = new Avance(prog, totalConPausas);

        // Dónde empieza y dónde termina de verdad el sonido de cada audio, en marcos.
        long[] ini = new long[cuantos];
        long[] fin = new long[cuantos];
        for (int k = 0; k < cuantos; k++) {
            revisarCancelado(can);
            File f = entradas.get(k);
            long t = f.length() / B;
            ini[k] = pulir && k > 0 ? silencioInicio(f, t) : 0;
            fin[k] = pulir && k < cuantos - 1 ? t - silencioFinal(f, t) : t;
            if (fin[k] <= ini[k]) {
                // Un audio que es todo silencio se deja como está.
                ini[k] = 0;
                fin[k] = t;
            }
        }
        // Marcos que se cruzan en cada unión (cero si hay pausa).
        long[] cruce = new long[cuantos - 1];
        if (pulir && pausa <= 0) {
            for (int j = 0; j < cuantos - 1; j++) {
                long a = fin[j] - ini[j];
                long b = fin[j + 1] - ini[j + 1];
                cruce[j] = Math.max(0, Math.min(CRUCE_MAX, Math.min(a, b) / 4));
            }
        }

        salida.delete();
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            long hecho = 0; // en bytes
            for (int k = 0; k < cuantos; k++) {
                File f = entradas.get(k);
                if (k > 0 && pausa > 0) {
                    escribirSilencio(os, pausa);
                    hecho += pausa * B;
                    av.hecho(hecho / B);
                }
                long desde = ini[k] + (k > 0 ? cruce[k - 1] : 0);
                long hasta = fin[k] - (k < cuantos - 1 ? cruce[k] : 0);
                hecho = copiar(f, desde, hasta, os, av, hecho, can);
                if (k < cuantos - 1 && cruce[k] > 0) {
                    revisarCancelado(can);
                    int x = (int) cruce[k];
                    short[] a = leerMarcos(f, fin[k] - x, x);
                    short[] b = leerMarcos(entradas.get(k + 1), ini[k + 1], x);
                    escribirCruce(os, a, b, x);
                    hecho += (long) x * B;
                    av.hecho(hecho / B);
                }
            }
        } catch (Exception e) {
            salida.delete();
            throw e;
        }
        if (prog != null) prog.porcentaje(100);
    }

    // ---------- Insertar una pausa (versión 1.5) ----------

    /** Copia el audio con un silencio de la cantidad de marcos pedida metido en el marco momento. */
    static void insertarSilencio(File entrada, File salida, long momento, long marcos,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        long total = entrada.length() / B;
        long m = Math.max(0, Math.min(momento, total));
        if (total <= 0) throw new Exception("No hay audio donde poner la pausa.");
        Avance av = new Avance(prog, total + marcos);
        salida.delete();
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            long hecho = copiar(entrada, 0, m, os, av, 0, can);
            escribirSilencio(os, marcos);
            hecho += marcos * B;
            copiar(entrada, m, total, os, av, hecho, can);
        } catch (Exception e) {
            salida.delete();
            throw e;
        }
        if (prog != null) prog.porcentaje(100);
    }

    // ---------- Quitar un tramo ----------

    /** Copia el audio sin el tramo [desde, hasta): queda lo de antes seguido de lo de después. */
    static void quitarTramo(File entrada, File salida, long desde, long hasta, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        long total = entrada.length() / B;
        long d = Math.max(0, Math.min(desde, total));
        long h = Math.max(d, Math.min(hasta, total));
        long quedan = d + (total - h);
        if (h <= d) throw new Exception("El tramo no tiene nada de audio.");
        if (quedan <= 0) {
            throw new Exception("Ese tramo es todo el audio: si lo quito no quedaría nada.");
        }
        Avance av = new Avance(prog, quedan);
        salida.delete();
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            long hecho = copiar(entrada, 0, d, os, av, 0, can);
            copiar(entrada, h, total, os, av, hecho, can);
        } catch (Exception e) {
            salida.delete();
            throw e;
        }
        if (prog != null) prog.porcentaje(100);
    }

    /**
     * Lo que se oye en el empalme al quitar el tramo [desde, hasta): unos segundos de antes
     * seguidos de unos segundos de después.
     */
    static short[] vistaEmpalme(File pcm, long desde, long hasta, int segundos) throws Exception {
        long total = pcm.length() / B;
        long d = Math.max(0, Math.min(desde, total));
        long h = Math.max(d, Math.min(hasta, total));
        long a0 = Math.max(0, d - (long) segundos * Audio.HZ);
        int n1 = (int) (d - a0);
        int n2 = (int) Math.max(0, Math.min((long) segundos * Audio.HZ, total - h));
        short[] datos = new short[2 * (n1 + n2)];
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            l.buscar(a0);
            l.leer(datos, 0, n1);
            l.buscar(h);
            l.leer(datos, n1, n2);
        }
        return datos;
    }

    // ---------- Lectura con memoria de trabajo pequeña ----------

    /** Un audio de trabajo al que se puede pedir cualquier tramo; fuera del audio hay silencio. */
    private static final class Fuente implements Closeable {
        final long marcos;
        private final RandomAccessFile raf;
        private static final int CAP = 1 << 16;
        private final byte[] bytes = new byte[CAP * B];
        private long ini = 0;
        private int nc = 0;

        Fuente(File f) throws IOException {
            raf = new RandomAccessFile(f, "r");
            marcos = f.length() / B;
        }

        private void cargar(long desde) throws IOException {
            long d = Math.max(0, desde);
            long fin = Math.min(marcos, d + CAP);
            ini = d;
            nc = (int) Math.max(0, fin - d);
            if (nc > 0) {
                raf.seek(d * B);
                raf.readFully(bytes, 0, nc * B);
            }
        }

        /** Escribe en dst (estéreo intercalado) n marcos que empiezan en el marco p. */
        void leer(long p, short[] dst, int n) throws IOException {
            int i = 0;
            while (i < n) {
                long m = p + i;
                if (m < 0 || m >= marcos) {
                    dst[2 * i] = 0;
                    dst[2 * i + 1] = 0;
                    i++;
                    continue;
                }
                if (m < ini || m >= ini + nc) cargar(Math.max(0, m - 16384));
                int k = (int) (m - ini);
                int copiar = Math.min(n - i, nc - k);
                int b = k * B;
                for (int j = 0; j < copiar; j++) {
                    dst[2 * (i + j)] = (short) ((bytes[b] & 0xFF) | (bytes[b + 1] << 8));
                    dst[2 * (i + j) + 1] = (short) ((bytes[b + 2] & 0xFF) | (bytes[b + 3] << 8));
                    b += B;
                }
                i += copiar;
            }
        }

        @Override
        public void close() throws IOException {
            raf.close();
        }
    }

    private static final class Salida {
        private final OutputStream os;
        private final byte[] buf = new byte[1 << 16];
        private int nb = 0;

        Salida(OutputStream os) {
            this.os = os;
        }

        void marco(int l, int r) throws IOException {
            if (nb + B > buf.length) {
                os.write(buf, 0, nb);
                nb = 0;
            }
            buf[nb++] = (byte) (l & 0xFF);
            buf[nb++] = (byte) ((l >> 8) & 0xFF);
            buf[nb++] = (byte) (r & 0xFF);
            buf[nb++] = (byte) ((r >> 8) & 0xFF);
        }

        void vaciar() throws IOException {
            if (nb > 0) {
                os.write(buf, 0, nb);
                nb = 0;
            }
        }
    }

    private static int limitar(double v) {
        long r = Math.round(v);
        if (r > 32767) return 32767;
        if (r < -32768) return -32768;
        return (int) r;
    }

    // ---------- Cambiar la velocidad ----------

    /** Cuánto durará el audio con esa velocidad, en marcos. */
    static long marcosConVelocidad(long marcos, double factor) {
        return (long) Math.floor(marcos / factor);
    }

    /**
     * Cambia la velocidad de un audio de trabajo y guarda el resultado en otro archivo. factor 2
     * es el doble de rápido (dura la mitad) y 0,5 es el doble de lento. Con conservarTono la voz
     * no cambia de tono: se usa un método que repite o salta pedacitos del sonido (WSOLA). Sin
     * conservarlo, cambia el tono junto con la velocidad, como un casete.
     */
    static void velocidad(File entrada, File salida, double factor, boolean conservarTono,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        if (!(factor >= VEL_MIN && factor <= VEL_MAX)) {
            throw new Exception("La velocidad tiene que estar entre 0,25 y 4.");
        }
        if (entrada.length() / B <= 0) throw new Exception("No hay audio que procesar.");
        salida.delete();
        try (Fuente src = new Fuente(entrada);
                OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            Salida out = new Salida(os);
            if (Math.abs(factor - 1.0) < 0.005) {
                copiarTodo(src, out, prog, can);
            } else if (conservarTono) {
                wsola(src, factor, out, prog, can);
            } else {
                remuestrear(src, factor, out, prog, can);
            }
            out.vaciar();
        } catch (Exception e) {
            salida.delete();
            throw e;
        }
        if (prog != null) prog.porcentaje(100);
    }

    private static void copiarTodo(Fuente src, Salida out, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        Avance av = new Avance(prog, src.marcos);
        short[] t = new short[2 * 4096];
        for (long p = 0; p < src.marcos; p += 4096) {
            revisarCancelado(can);
            int n = (int) Math.min(4096, src.marcos - p);
            src.leer(p, t, n);
            for (int i = 0; i < n; i++) out.marco(t[2 * i], t[2 * i + 1]);
            av.hecho(p + n);
        }
    }

    /** Cambia la velocidad y el tono a la vez, leyendo el audio más rápido o más lento. */
    private static void remuestrear(Fuente src, double f, Salida out, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        final int N = 4096;
        long salidaMarcos = marcosConVelocidad(src.marcos, f);
        Avance av = new Avance(prog, salidaMarcos);
        short[] e = new short[2 * ((int) (N * f) + 8)];
        for (long j0 = 0; j0 < salidaMarcos; j0 += N) {
            revisarCancelado(can);
            int nj = (int) Math.min(N, salidaMarcos - j0);
            long base = (long) Math.floor(j0 * f);
            long ultimo = (long) Math.floor((j0 + nj - 1) * f);
            int necesito = (int) (ultimo - base) + 2;
            src.leer(base, e, necesito);
            for (int j = 0; j < nj; j++) {
                double pos = (j0 + j) * f;
                long i0 = (long) Math.floor(pos);
                double fr = pos - i0;
                int k = (int) (i0 - base);
                double l0 = e[2 * k];
                double r0 = e[2 * k + 1];
                double l1 = e[2 * k + 2];
                double r1 = e[2 * k + 3];
                out.marco(limitar(l0 + (l1 - l0) * fr), limitar(r0 + (r1 - r0) * fr));
            }
            av.hecho(j0 + nj);
        }
    }

    // WSOLA: tramos de 2048 marcos (46 ms) que se solapan a la mitad; cada tramo nuevo se toma, cerca
    // de donde le toca, del lugar que mejor continúa al anterior.
    private static final int HS = 1024;
    private static final int TRAMO = 2 * HS;
    private static final int DELTA = 441;
    private static final int PASO_BUSQUEDA = 2;
    private static final int SALTO_MUESTRA = 4;

    private static void wsola(Fuente src, double f, Salida out, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        final long salidaMarcos = marcosConVelocidad(src.marcos, f);
        if (salidaMarcos <= 0) return;
        Avance av = new Avance(prog, salidaMarcos);

        final double[] ventana = new double[TRAMO];
        for (int i = 0; i < TRAMO; i++) ventana[i] = 0.5 * (1 - Math.cos(2 * Math.PI * i / TRAMO));

        final short[] tramo = new short[2 * TRAMO];
        final short[] refEst = new short[2 * HS];
        final int largoBusqueda = 2 * DELTA + HS;
        final short[] busca = new short[2 * largoBusqueda];
        final int[] mono = new int[largoBusqueda];
        final int nRef = HS / SALTO_MUESTRA;
        final int[] ref = new int[nRef];
        final double[] ola = new double[2 * TRAMO];

        long emitidos = 0;
        long previo = 0;
        final long cuantos = (salidaMarcos + HS - 1) / HS + 1;
        for (long k = 0; k < cuantos && emitidos < salidaMarcos; k++) {
            revisarCancelado(can);
            long p;
            if (k == 0) {
                p = 0;
            } else {
                long nominal = Math.round(k * HS * f);
                long desde = nominal - DELTA;
                src.leer(previo + HS, refEst, HS);
                for (int i = 0; i < nRef; i++) {
                    int q = i * SALTO_MUESTRA;
                    ref[i] = (refEst[2 * q] + refEst[2 * q + 1]) >> 1;
                }
                src.leer(desde, busca, largoBusqueda);
                for (int i = 0; i < largoBusqueda; i++) mono[i] = (busca[2 * i] + busca[2 * i + 1]) >> 1;
                double mejor = -Double.MAX_VALUE;
                int mejorC = DELTA;
                for (int c = 0; c <= 2 * DELTA; c += PASO_BUSQUEDA) {
                    long corr = 0;
                    long energia = 0;
                    int q = c;
                    for (int i = 0; i < nRef; i++) {
                        int v = mono[q];
                        corr += (long) v * ref[i];
                        energia += (long) v * v;
                        q += SALTO_MUESTRA;
                    }
                    double puntos = corr / Math.sqrt(energia + 1.0);
                    if (puntos > mejor) {
                        mejor = puntos;
                        mejorC = c;
                    }
                }
                p = desde + mejorC;
                if (p < 0) p = 0;
            }
            src.leer(p, tramo, TRAMO);
            for (int i = 0; i < TRAMO; i++) {
                // El primer tramo no baja desde cero: el audio empieza con su sonido completo.
                double w = (k == 0 && i < HS) ? 1.0 : ventana[i];
                ola[2 * i] += tramo[2 * i] * w;
                ola[2 * i + 1] += tramo[2 * i + 1] * w;
            }
            int listos = (int) Math.min(HS, salidaMarcos - emitidos);
            for (int i = 0; i < listos; i++) out.marco(limitar(ola[2 * i]), limitar(ola[2 * i + 1]));
            emitidos += listos;
            System.arraycopy(ola, 2 * HS, ola, 0, 2 * HS);
            java.util.Arrays.fill(ola, 2 * HS, 2 * TRAMO, 0.0);
            previo = p;
            av.hecho(emitidos);
        }
    }

    // ---------- Cambiar el tono, sin cambiar la velocidad (versión 1.8) ----------

    /** Lo más que se puede subir o bajar el tono, en semitonos: una octava hacia cada lado. */
    static final double TONO_MIN = -12.0;
    static final double TONO_MAX = 12.0;

    /** La razón de frecuencias de un cambio de tono: 12 semitonos son el doble (una octava). */
    static double razonTono(double semitonos) {
        return Math.pow(2.0, semitonos / 12.0);
    }

    private static Audio.Progreso tramoProgreso(final Audio.Progreso p, final int ini, final int fin) {
        if (p == null) return null;
        return v -> p.porcentaje(ini + v * (fin - ini) / 100);
    }

    /**
     * Cambia el tono de un audio de trabajo sin cambiar su duración ni su velocidad. Primero estira
     * o encoge el audio con WSOLA, que conserva el tono, y después lo lee más rápido o más lento
     * para que el tono suba o baje y la duración vuelva a ser la de antes. semitonos positivos
     * suben el tono y negativos lo bajan.
     */
    static void tono(File entrada, File salida, double semitonos, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        if (!(semitonos >= TONO_MIN - 0.001 && semitonos <= TONO_MAX + 0.001)) {
            throw new Exception("El cambio de tono tiene que estar entre menos 12 y más 12 semitonos.");
        }
        if (entrada.length() / B <= 0) throw new Exception("No hay audio que procesar.");
        final double razon = razonTono(Math.max(TONO_MIN, Math.min(TONO_MAX, semitonos)));
        salida.delete();
        if (Math.abs(razon - 1.0) < 0.0005) {
            try (Fuente src = new Fuente(entrada);
                    OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
                Salida out = new Salida(os);
                copiarTodo(src, out, prog, can);
                out.vaciar();
            } catch (Exception e) {
                salida.delete();
                throw e;
            }
            if (prog != null) prog.porcentaje(100);
            return;
        }
        final File estirado = new File(salida.getPath() + ".est");
        estirado.delete();
        try {
            // Paso 1: dura 'razon' veces más (o menos), con el mismo tono.
            try (Fuente src = new Fuente(entrada);
                    OutputStream os = new BufferedOutputStream(new FileOutputStream(estirado), 1 << 16)) {
                Salida out = new Salida(os);
                wsola(src, 1.0 / razon, out, tramoProgreso(prog, 0, 60), can);
                out.vaciar();
            }
            // Paso 2: se lee a 'razon' veces la velocidad: sube el tono y la duración vuelve a la original.
            try (Fuente src = new Fuente(estirado);
                    OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
                Salida out = new Salida(os);
                remuestrear(src, razon, out, tramoProgreso(prog, 60, 99), can);
                out.vaciar();
            }
        } catch (Exception e) {
            salida.delete();
            throw e;
        } finally {
            estirado.delete();
        }
        if (prog != null) prog.porcentaje(100);
    }

    /**
     * Cambia el tono de unos segundos del audio, a partir de un punto, y los devuelve para
     * escucharlos. tmpEntrada y tmpSalida son archivos de trabajo que se borran al terminar.
     */
    static short[] vistaPreviaTono(File pcm, double semitonos, long desde, int segundos,
            File tmpEntrada, File tmpSalida) throws Exception {
        long total = pcm.length() / B;
        long d = Math.max(0, Math.min(desde, total));
        long n = Math.min((long) segundos * Audio.HZ, total - d);
        if (n <= 0) throw new Exception("No hay audio en ese punto.");
        try {
            Audio.recortarPcm(pcm, tmpEntrada, d, d + n, null, null);
            tono(tmpEntrada, tmpSalida, semitonos, null, null);
            return leerTodo(tmpSalida);
        } finally {
            tmpEntrada.delete();
            tmpSalida.delete();
        }
    }

    // ---------- Vista previa de la velocidad ----------

    private static short[] leerTodo(File pcm) throws Exception {
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            int n = (int) l.marcos;
            short[] d = new short[2 * n];
            l.leer(d, 0, n);
            return d;
        }
    }

    /**
     * Cambia la velocidad de unos segundos del audio, a partir de un punto, y los devuelve para
     * escucharlos. tmpEntrada y tmpSalida son archivos de trabajo que se borran al terminar.
     */
    static short[] vistaPreviaVelocidad(File pcm, double factor, boolean conservarTono, long desde,
            int segundos, File tmpEntrada, File tmpSalida) throws Exception {
        long total = pcm.length() / B;
        long d = Math.max(0, Math.min(desde, total));
        long n = Math.min((long) segundos * Audio.HZ, total - d);
        if (n <= 0) throw new Exception("No hay audio en ese punto.");
        try {
            Audio.recortarPcm(pcm, tmpEntrada, d, d + n, null, null);
            velocidad(tmpEntrada, tmpSalida, factor, conservarTono, null, null);
            return leerTodo(tmpSalida);
        } finally {
            tmpEntrada.delete();
            tmpSalida.delete();
        }
    }
}
