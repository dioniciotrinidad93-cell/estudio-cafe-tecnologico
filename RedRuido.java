package com.cafetecnologico.estudio;

/**
 * RNNoise 0.1.1 pasado a Java (versión 2.6): la red neuronal de Xiph.Org que separa la voz del ruido
 * de fondo, sin librerías externas ni código nativo. Trabaja con sonido mono a 48.000 muestras por
 * segundo, en cuadros de 480 muestras (10 milisegundos), con la escala de 16 bits. Lo que entrega
 * sale 480 muestras más tarde que lo que recibe.
 *
 * Basado en denoise.c, rnn.c, pitch.c y celt_lpc.c de RNNoise. Licencia original:
 *
 * Copyright (c) 2017 Mozilla. Copyright (c) 2007-2017 Jean-Marc Valin. Copyright (c) 2005-2017
 * Xiph.Org Foundation. Copyright (c) 2003-2004 Mark Borgerding.
 *
 * Redistribution and use in source and binary forms, with or without modification, are permitted
 * provided that the following conditions are met:
 * - Redistributions of source code must retain the above copyright notice, this list of conditions
 *   and the following disclaimer.
 * - Redistributions in binary form must reproduce the above copyright notice, this list of
 *   conditions and the following disclaimer in the documentation and/or other materials provided
 *   with the distribution.
 * - Neither the name of the Xiph.Org Foundation nor the names of its contributors may be used to
 *   endorse or promote products derived from this software without specific prior written
 *   permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR
 * IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND
 * FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE FOUNDATION OR CONTRIBUTORS
 * BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA,
 * OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT
 * OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
final class RedRuido {

    static final int CUADRO = 480;
    private static final int VENTANA = 2 * CUADRO;
    private static final int FRECUENCIAS = CUADRO + 1;
    private static final int TONO_MIN = 60;
    private static final int TONO_MAX = 768;
    private static final int TONO_CUADRO = 960;
    private static final int TONO_BUF = TONO_MAX + TONO_CUADRO;
    private static final int BANDAS = 22;
    private static final int MEMORIA_CEPS = 8;
    private static final int DELTA_CEPS = 6;
    private static final int RASGOS = BANDAS + 3 * DELTA_CEPS + 2;

    /** Límites de las bandas, en pasos de 200 Hz (se multiplican por 4 para el índice). */
    private static final int[] BORDES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 14, 16, 20, 24, 28, 34,
        40, 48, 60, 78, 100};

    private static final float[] MEDIA_VENTANA = new float[CUADRO];
    private static final float[] TABLA_DCT = new float[BANDAS * BANDAS];
    private static final float[] COS = new float[VENTANA];
    private static final float[] SEN = new float[VENTANA];
    private static final float[] TANSIG = new float[201];

    static {
        for (int i = 0; i < CUADRO; i++) {
            double s = Math.sin(.5 * Math.PI * (i + .5) / CUADRO);
            MEDIA_VENTANA[i] = (float) Math.sin(.5 * Math.PI * s * s);
        }
        for (int i = 0; i < BANDAS; i++) {
            for (int j = 0; j < BANDAS; j++) {
                float v = (float) Math.cos((i + .5) * j * Math.PI / BANDAS);
                if (j == 0) v *= (float) Math.sqrt(.5);
                TABLA_DCT[i * BANDAS + j] = v;
            }
        }
        for (int i = 0; i < VENTANA; i++) {
            COS[i] = (float) Math.cos(-2 * Math.PI * i / VENTANA);
            SEN[i] = (float) Math.sin(-2 * Math.PI * i / VENTANA);
        }
        for (int i = 0; i < TANSIG.length; i++) TANSIG[i] = (float) Math.tanh(0.04 * i);
    }

    // ----- La red -----

    private static final int TANH = 0;
    private static final int SIGMOIDE = 1;
    private static final int RELU = 2;

    /** Una capa densa o recurrente: sus pesos están seguidos dentro del arreglo de pesos. */
    private static final class Capa {
        int entradas;
        int neuronas;
        int activacion;
        int pesos;
        int recurrentes = -1;
        int sesgo;
    }

    private static byte[] w;
    private static Capa densaEntrada;
    private static Capa gruVoz;
    private static Capa gruRuido;
    private static Capa gruLimpieza;
    private static Capa salidaGanancias;
    private static Capa salidaVoz;

    private static synchronized void cargar() {
        if (w != null) return;
        byte[] datos = new byte[RuidoPesos.BYTES];
        int n = 0;
        int acumulado = 0;
        int bits = 0;
        for (String parte : RuidoPesos.partes()) {
            for (int i = 0; i < parte.length(); i++) {
                char c = parte.charAt(i);
                int v;
                if (c >= 'A' && c <= 'Z') v = c - 'A';
                else if (c >= 'a' && c <= 'z') v = c - 'a' + 26;
                else if (c >= '0' && c <= '9') v = c - '0' + 52;
                else if (c == '+') v = 62;
                else if (c == '/') v = 63;
                else continue;
                acumulado = (acumulado << 6) | v;
                bits += 6;
                if (bits >= 8) {
                    bits -= 8;
                    if (n < datos.length) datos[n++] = (byte) (acumulado >> bits);
                }
            }
        }
        if (n != datos.length) throw new IllegalStateException("Pesos de la red incompletos.");
        int[] p = {0};
        densaEntrada = densa(p, 42, 24, TANH);
        gruVoz = gru(p, 24, 24, RELU);
        gruRuido = gru(p, 90, 48, RELU);
        gruLimpieza = gru(p, 114, 96, RELU);
        salidaGanancias = densa(p, 96, 22, SIGMOIDE);
        salidaVoz = densa(p, 24, 1, SIGMOIDE);
        w = datos;
    }

    private static Capa densa(int[] p, int entradas, int neuronas, int activacion) {
        Capa c = new Capa();
        c.entradas = entradas;
        c.neuronas = neuronas;
        c.activacion = activacion;
        c.pesos = p[0];
        p[0] += entradas * neuronas;
        c.sesgo = p[0];
        p[0] += neuronas;
        return c;
    }

    private static Capa gru(int[] p, int entradas, int neuronas, int activacion) {
        Capa c = new Capa();
        c.entradas = entradas;
        c.neuronas = neuronas;
        c.activacion = activacion;
        c.pesos = p[0];
        p[0] += 3 * entradas * neuronas;
        c.recurrentes = p[0];
        p[0] += 3 * neuronas * neuronas;
        c.sesgo = p[0];
        p[0] += 3 * neuronas;
        return c;
    }

    private static float tansig(float x) {
        if (!(x < 8)) return 1;
        if (!(x > -8)) return -1;
        float signo = 1;
        if (x < 0) {
            x = -x;
            signo = -1;
        }
        int i = (int) Math.floor(.5f + 25 * x);
        x -= .04f * i;
        float y = TANSIG[i];
        float dy = 1 - y * y;
        y = y + x * dy * (1 - y * x);
        return signo * y;
    }

    private static float activar(int tipo, float x) {
        if (tipo == SIGMOIDE) return .5f + .5f * tansig(.5f * x);
        if (tipo == TANH) return tansig(x);
        return x < 0 ? 0 : x;
    }

    private static void calcularDensa(Capa c, float[] salida, float[] entrada) {
        int n = c.neuronas;
        for (int i = 0; i < n; i++) {
            float suma = w[c.sesgo + i];
            for (int j = 0; j < c.entradas; j++) suma += w[c.pesos + j * n + i] * entrada[j];
            salida[i] = activar(c.activacion, suma / 256f);
        }
    }

    private static void calcularGru(Capa c, float[] estado, float[] entrada, float[] z, float[] r,
            float[] h) {
        int n = c.neuronas;
        int m = c.entradas;
        int paso = 3 * n;
        for (int puerta = 0; puerta < 2; puerta++) {
            float[] destino = puerta == 0 ? z : r;
            for (int i = 0; i < n; i++) {
                float suma = w[c.sesgo + puerta * n + i];
                for (int j = 0; j < m; j++) suma += w[c.pesos + puerta * n + j * paso + i] * entrada[j];
                for (int j = 0; j < n; j++) {
                    suma += w[c.recurrentes + puerta * n + j * paso + i] * estado[j];
                }
                destino[i] = activar(SIGMOIDE, suma / 256f);
            }
        }
        for (int i = 0; i < n; i++) {
            float suma = w[c.sesgo + 2 * n + i];
            for (int j = 0; j < m; j++) suma += w[c.pesos + 2 * n + j * paso + i] * entrada[j];
            for (int j = 0; j < n; j++) {
                suma += w[c.recurrentes + 2 * n + j * paso + i] * estado[j] * r[j];
            }
            h[i] = z[i] * estado[i] + (1 - z[i]) * activar(c.activacion, suma / 256f);
        }
        System.arraycopy(h, 0, estado, 0, n);
    }

    // ----- El estado de cada canal -----

    private final float[] memAnalisis = new float[CUADRO];
    private final float[][] memCeps = new float[MEMORIA_CEPS][BANDAS];
    private int memId;
    private final float[] memSintesis = new float[CUADRO];
    private final float[] bufTono = new float[TONO_BUF];
    private float ultimaGanancia;
    private int ultimoPeriodo;
    private final float[] memAltos = new float[2];
    private final float[] ultimas = new float[BANDAS];
    private final float[] estadoVoz = new float[24];
    private final float[] estadoRuido = new float[48];
    private final float[] estadoLimpieza = new float[96];

    // Espacios de trabajo, para no pedir memoria en cada cuadro.
    private final float[] xr = new float[FRECUENCIAS];
    private final float[] xi = new float[FRECUENCIAS];
    private final float[] pr = new float[FRECUENCIAS];
    private final float[] pi = new float[FRECUENCIAS];
    private final float[] filtrado = new float[CUADRO];
    private final float[] ventana = new float[VENTANA];
    private final float[] entradaRe = new float[VENTANA];
    private final float[] entradaIm = new float[VENTANA];
    private final float[] salidaRe = new float[VENTANA];
    private final float[] salidaIm = new float[VENTANA];
    private final float[] tmpRe = new float[8];
    private final float[] tmpIm = new float[8];
    private final float[] ex = new float[BANDAS];
    private final float[] ep = new float[BANDAS];
    private final float[] exp = new float[BANDAS];
    private final float[] rasgos = new float[RASGOS];
    private final float[] ganancias = new float[BANDAS];
    private final float[] porFrecuencia = new float[FRECUENCIAS];
    private final float[] bajo = new float[TONO_BUF / 2];
    private final float[] densaSal = new float[24];
    private final float[] vozSal = new float[1];
    private final float[] entradaRuido = new float[90];
    private final float[] entradaLimpieza = new float[114];
    private final float[] gz = new float[96];
    private final float[] gr = new float[96];
    private final float[] gh = new float[96];

    RedRuido() {
        cargar();
    }

    // ----- Transformada de Fourier de 960 puntos -----

    /** Cooley y Tukey de base mixta: n se divide en 4, 4, 4, 3 y 5. */
    private void fft(int n, int base, int salto, int destino) {
        if (n == 1) {
            salidaRe[destino] = entradaRe[base];
            salidaIm[destino] = entradaIm[base];
            return;
        }
        int p = n % 4 == 0 ? 4 : n % 3 == 0 ? 3 : 5;
        int m = n / p;
        for (int q = 0; q < p; q++) fft(m, base + q * salto, salto * p, destino + q * m);
        int unidad = VENTANA / n;
        for (int k = 0; k < m; k++) {
            for (int q = 0; q < p; q++) {
                tmpRe[q] = salidaRe[destino + q * m + k];
                tmpIm[q] = salidaIm[destino + q * m + k];
            }
            for (int s = 0; s < p; s++) {
                int f = k + s * m;
                float re = 0;
                float im = 0;
                for (int q = 0; q < p; q++) {
                    int t = (int) ((long) q * f * unidad % VENTANA);
                    re += tmpRe[q] * COS[t] - tmpIm[q] * SEN[t];
                    im += tmpRe[q] * SEN[t] + tmpIm[q] * COS[t];
                }
                salidaRe[destino + f] = re;
                salidaIm[destino + f] = im;
            }
        }
    }

    private void transformar(float[] re, float[] im, float[] señal) {
        for (int i = 0; i < VENTANA; i++) {
            entradaRe[i] = señal[i];
            entradaIm[i] = 0;
        }
        fft(VENTANA, 0, 1, 0);
        for (int i = 0; i < FRECUENCIAS; i++) {
            re[i] = salidaRe[i] / VENTANA;
            im[i] = salidaIm[i] / VENTANA;
        }
    }

    private void destransformar(float[] señal, float[] re, float[] im) {
        for (int i = 0; i < FRECUENCIAS; i++) {
            entradaRe[i] = re[i];
            entradaIm[i] = im[i];
        }
        for (int i = FRECUENCIAS; i < VENTANA; i++) {
            entradaRe[i] = re[VENTANA - i];
            entradaIm[i] = -im[VENTANA - i];
        }
        fft(VENTANA, 0, 1, 0);
        señal[0] = salidaRe[0];
        for (int i = 1; i < VENTANA; i++) señal[i] = salidaRe[VENTANA - i];
    }

    private static void aplicarVentana(float[] x) {
        for (int i = 0; i < CUADRO; i++) {
            x[i] *= MEDIA_VENTANA[i];
            x[VENTANA - 1 - i] *= MEDIA_VENTANA[i];
        }
    }

    // ----- Bandas -----

    private static void correlacionPorBanda(float[] banda, float[] ar, float[] ai, float[] br,
            float[] bi) {
        for (int i = 0; i < BANDAS; i++) banda[i] = 0;
        for (int i = 0; i < BANDAS - 1; i++) {
            int tam = (BORDES[i + 1] - BORDES[i]) << 2;
            int ini = BORDES[i] << 2;
            for (int j = 0; j < tam; j++) {
                float frac = (float) j / tam;
                float v = ar[ini + j] * br[ini + j] + ai[ini + j] * bi[ini + j];
                banda[i] += (1 - frac) * v;
                banda[i + 1] += frac * v;
            }
        }
        banda[0] *= 2;
        banda[BANDAS - 1] *= 2;
    }

    private static void repartirPorFrecuencia(float[] g, float[] banda) {
        for (int i = 0; i < FRECUENCIAS; i++) g[i] = 0;
        for (int i = 0; i < BANDAS - 1; i++) {
            int tam = (BORDES[i + 1] - BORDES[i]) << 2;
            int ini = BORDES[i] << 2;
            for (int j = 0; j < tam; j++) {
                float frac = (float) j / tam;
                g[ini + j] = (1 - frac) * banda[i] + frac * banda[i + 1];
            }
        }
    }

    private static void dct(float[] salida, int desde, int cuantos, float[] entrada) {
        float escala = (float) Math.sqrt(2. / 22);
        for (int i = 0; i < cuantos; i++) {
            float suma = 0;
            for (int j = 0; j < BANDAS; j++) suma += entrada[j] * TABLA_DCT[j * BANDAS + i];
            salida[desde + i] = suma * escala;
        }
    }

    // ----- Tono de la voz -----

    private void reducirTono() {
        float[] x = bufTono;
        int mitad = TONO_BUF >> 1;
        for (int i = 1; i < mitad; i++) {
            bajo[i] = .5f * (.5f * (x[2 * i - 1] + x[2 * i + 1]) + x[2 * i]);
        }
        bajo[0] = .5f * (.5f * x[1] + x[0]);
        float[] ac = new float[5];
        for (int k = 0; k <= 4; k++) {
            float d = 0;
            for (int i = k; i < mitad; i++) d += bajo[i] * bajo[i - k];
            ac[k] = d;
        }
        ac[0] *= 1.0001f;
        for (int i = 1; i <= 4; i++) ac[i] -= ac[i] * (.008f * i) * (.008f * i);
        float[] lpc = new float[4];
        if (ac[0] != 0) {
            float error = ac[0];
            for (int i = 0; i < 4; i++) {
                float rr = 0;
                for (int j = 0; j < i; j++) rr += lpc[j] * ac[i - j];
                rr += ac[i + 1];
                float r = -rr / error;
                lpc[i] = r;
                for (int j = 0; j < (i + 1) >> 1; j++) {
                    float t1 = lpc[j];
                    float t2 = lpc[i - 1 - j];
                    lpc[j] = t1 + r * t2;
                    lpc[i - 1 - j] = t2 + r * t1;
                }
                error = error - (r * r) * error;
                if (error < .001f * ac[0]) break;
            }
        }
        float t = 1;
        for (int i = 0; i < 4; i++) {
            t = .9f * t;
            lpc[i] *= t;
        }
        float c = .8f;
        float n0 = lpc[0] + .8f;
        float n1 = lpc[1] + c * lpc[0];
        float n2 = lpc[2] + c * lpc[1];
        float n3 = lpc[3] + c * lpc[2];
        float n4 = c * lpc[3];
        float m0 = 0;
        float m1 = 0;
        float m2 = 0;
        float m3 = 0;
        float m4 = 0;
        for (int i = 0; i < mitad; i++) {
            float v = bajo[i];
            float suma = v + n0 * m0 + n1 * m1 + n2 * m2 + n3 * m3 + n4 * m4;
            m4 = m3;
            m3 = m2;
            m2 = m1;
            m1 = m0;
            m0 = v;
            bajo[i] = suma;
        }
    }

    private static float producto(float[] a, int ia, float[] b, int ib, int n) {
        float s = 0;
        for (int i = 0; i < n; i++) s += a[ia + i] * b[ib + i];
        return s;
    }

    private static void mejoresTonos(float[] xcorr, float[] y, int largo, int maximo, int[] mejor) {
        float syy = 1;
        float num0 = -1;
        float num1 = -1;
        float den0 = 0;
        float den1 = 0;
        mejor[0] = 0;
        mejor[1] = 1;
        for (int j = 0; j < largo; j++) syy += y[j] * y[j];
        for (int i = 0; i < maximo; i++) {
            if (xcorr[i] > 0) {
                float v = xcorr[i] * 1e-12f;
                float num = v * v;
                if (num * den1 > num1 * syy) {
                    if (num * den0 > num0 * syy) {
                        num1 = num0;
                        den1 = den0;
                        mejor[1] = mejor[0];
                        num0 = num;
                        den0 = syy;
                        mejor[0] = i;
                    } else {
                        num1 = num;
                        den1 = syy;
                        mejor[1] = i;
                    }
                }
            }
            syy += y[i + largo] * y[i + largo] - y[i] * y[i];
            syy = Math.max(1, syy);
        }
    }

    private int buscarTono() {
        int largo = TONO_CUADRO;
        int maximo = TONO_MAX - 3 * TONO_MIN;
        int inicioX = TONO_MAX >> 1;
        int total = largo + maximo;
        float[] x4 = new float[largo >> 2];
        float[] y4 = new float[total >> 2];
        float[] xcorr = new float[maximo >> 1];
        for (int j = 0; j < x4.length; j++) x4[j] = bajo[inicioX + 2 * j];
        for (int j = 0; j < y4.length; j++) y4[j] = bajo[2 * j];
        for (int i = 0; i < maximo >> 2; i++) xcorr[i] = producto(x4, 0, y4, i, largo >> 2);
        int[] mejor = new int[2];
        mejoresTonos(xcorr, y4, largo >> 2, maximo >> 2, mejor);
        for (int i = 0; i < maximo >> 1; i++) {
            xcorr[i] = 0;
            if (Math.abs(i - 2 * mejor[0]) > 2 && Math.abs(i - 2 * mejor[1]) > 2) continue;
            xcorr[i] = Math.max(-1, producto(bajo, inicioX, bajo, i, largo >> 1));
        }
        mejoresTonos(xcorr, bajo, largo >> 1, maximo >> 1, mejor);
        int ajuste = 0;
        if (mejor[0] > 0 && mejor[0] < (maximo >> 1) - 1) {
            float a = xcorr[mejor[0] - 1];
            float b = xcorr[mejor[0]];
            float c = xcorr[mejor[0] + 1];
            if ((c - a) > .7f * (b - a)) ajuste = 1;
            else if ((a - c) > .7f * (b - c)) ajuste = -1;
        }
        return 2 * mejor[0] - ajuste;
    }

    private static final int[] SEGUNDA = {0, 0, 3, 2, 3, 2, 5, 2, 3, 2, 3, 2, 5, 2, 3, 2};

    private static float gananciaTono(float xy, float xx, float yy) {
        return (float) (xy / Math.sqrt(1 + xx * yy));
    }

    /** Corrige el período cuando se eligió un múltiplo. Deja el período en ultimoPeriodo. */
    private float quitarDobles(int periodo) {
        float[] x = bajo;
        int maxp = TONO_MAX / 2;
        int minp = TONO_MIN / 2;
        int t0 = periodo / 2;
        int previo = ultimoPeriodo / 2;
        int n = TONO_CUADRO / 2;
        int o = maxp;
        if (t0 >= maxp) t0 = maxp - 1;
        int t = t0;
        float xx = producto(x, o, x, o, n);
        float xy = producto(x, o, x, o - t0, n);
        float[] tabla = new float[maxp + 1];
        tabla[0] = xx;
        float yy = xx;
        for (int i = 1; i <= maxp; i++) {
            yy = yy + x[o - i] * x[o - i] - x[o + n - i] * x[o + n - i];
            tabla[i] = Math.max(0, yy);
        }
        yy = tabla[t0];
        float mejorXy = xy;
        float mejorYy = yy;
        float g = gananciaTono(xy, xx, yy);
        float g0 = g;
        for (int k = 2; k <= 15; k++) {
            int t1 = (2 * t0 + k) / (2 * k);
            if (t1 < minp) break;
            int t1b;
            if (k == 2) {
                t1b = t1 + t0 > maxp ? t0 : t0 + t1;
            } else {
                t1b = (2 * SEGUNDA[k] * t0 + k) / (2 * k);
            }
            float a = producto(x, o, x, o - t1, n);
            float b = producto(x, o, x, o - t1b, n);
            xy = .5f * (a + b);
            yy = .5f * (tabla[t1] + tabla[t1b]);
            float g1 = gananciaTono(xy, xx, yy);
            float cont = 0;
            if (Math.abs(t1 - previo) <= 1) cont = ultimaGanancia;
            else if (Math.abs(t1 - previo) <= 2 && 5 * k * k < t0) cont = .5f * ultimaGanancia;
            float umbral = Math.max(.3f, .7f * g0 - cont);
            if (t1 < 3 * minp) umbral = Math.max(.4f, .85f * g0 - cont);
            else if (t1 < 2 * minp) umbral = Math.max(.5f, .9f * g0 - cont);
            if (g1 > umbral) {
                mejorXy = xy;
                mejorYy = yy;
                t = t1;
                g = g1;
            }
        }
        mejorXy = Math.max(0, mejorXy);
        float pg = mejorYy <= mejorXy ? 1 : mejorXy / (mejorYy + 1);
        float c0 = producto(x, o, x, o - (t - 1), n);
        float c1 = producto(x, o, x, o - t, n);
        float c2 = producto(x, o, x, o - (t + 1), n);
        int ajuste = 0;
        if ((c2 - c0) > .7f * (c1 - c0)) ajuste = 1;
        else if ((c0 - c2) > .7f * (c1 - c2)) ajuste = -1;
        if (pg > g) pg = g;
        int final0 = 2 * t + ajuste;
        ultimoPeriodo = Math.max(TONO_MIN, final0);
        return pg;
    }

    // ----- Cada cuadro -----

    /** Prepara los rasgos que entran a la red. Devuelve true si el cuadro es silencio. */
    private boolean analizar() {
        System.arraycopy(memAnalisis, 0, ventana, 0, CUADRO);
        System.arraycopy(filtrado, 0, ventana, CUADRO, CUADRO);
        System.arraycopy(filtrado, 0, memAnalisis, 0, CUADRO);
        aplicarVentana(ventana);
        transformar(xr, xi, ventana);
        correlacionPorBanda(ex, xr, xi, xr, xi);

        System.arraycopy(bufTono, CUADRO, bufTono, 0, TONO_BUF - CUADRO);
        System.arraycopy(filtrado, 0, bufTono, TONO_BUF - CUADRO, CUADRO);
        reducirTono();
        int periodo = TONO_MAX - buscarTono();
        ultimaGanancia = quitarDobles(periodo);
        periodo = ultimoPeriodo;

        System.arraycopy(bufTono, TONO_BUF - VENTANA - periodo, ventana, 0, VENTANA);
        aplicarVentana(ventana);
        transformar(pr, pi, ventana);
        correlacionPorBanda(ep, pr, pi, pr, pi);
        correlacionPorBanda(exp, xr, xi, pr, pi);
        for (int i = 0; i < BANDAS; i++) exp[i] = (float) (exp[i] / Math.sqrt(.001 + ex[i] * ep[i]));
        dct(rasgos, BANDAS + 2 * DELTA_CEPS, DELTA_CEPS, exp);
        rasgos[BANDAS + 2 * DELTA_CEPS] -= 1.3f;
        rasgos[BANDAS + 2 * DELTA_CEPS + 1] -= 0.9f;
        rasgos[BANDAS + 3 * DELTA_CEPS] = .01f * (periodo - 300);

        float[] ly = new float[BANDAS];
        float maximo = -2;
        float seguir = -2;
        float energia = 0;
        for (int i = 0; i < BANDAS; i++) {
            ly[i] = (float) Math.log10(1e-2 + ex[i]);
            ly[i] = Math.max(maximo - 7, Math.max(seguir - 1.5f, ly[i]));
            maximo = Math.max(maximo, ly[i]);
            seguir = Math.max(seguir - 1.5f, ly[i]);
            energia += ex[i];
        }
        if (energia < 0.04f) {
            for (int i = 0; i < RASGOS; i++) rasgos[i] = 0;
            return true;
        }
        dct(rasgos, 0, BANDAS, ly);
        rasgos[0] -= 12;
        rasgos[1] -= 4;
        float[] c0 = memCeps[memId];
        float[] c1 = memCeps[(memId + MEMORIA_CEPS - 1) % MEMORIA_CEPS];
        float[] c2 = memCeps[(memId + MEMORIA_CEPS - 2) % MEMORIA_CEPS];
        System.arraycopy(rasgos, 0, c0, 0, BANDAS);
        memId++;
        for (int i = 0; i < DELTA_CEPS; i++) {
            rasgos[i] = c0[i] + c1[i] + c2[i];
            rasgos[BANDAS + i] = c0[i] - c2[i];
            rasgos[BANDAS + DELTA_CEPS + i] = c0[i] - 2 * c1[i] + c2[i];
        }
        if (memId == MEMORIA_CEPS) memId = 0;
        float variacion = 0;
        for (int i = 0; i < MEMORIA_CEPS; i++) {
            float minima = 1e15f;
            for (int j = 0; j < MEMORIA_CEPS; j++) {
                float d = 0;
                for (int k = 0; k < BANDAS; k++) {
                    float t = memCeps[i][k] - memCeps[j][k];
                    d += t * t;
                }
                if (j != i) minima = Math.min(minima, d);
            }
            variacion += minima;
        }
        rasgos[BANDAS + 3 * DELTA_CEPS + 1] = variacion / MEMORIA_CEPS - 2.1f;
        return false;
    }

    private void calcularRed() {
        calcularDensa(densaEntrada, densaSal, rasgos);
        calcularGru(gruVoz, estadoVoz, densaSal, gz, gr, gh);
        calcularDensa(salidaVoz, vozSal, estadoVoz);
        System.arraycopy(densaSal, 0, entradaRuido, 0, 24);
        System.arraycopy(estadoVoz, 0, entradaRuido, 24, 24);
        System.arraycopy(rasgos, 0, entradaRuido, 48, 42);
        calcularGru(gruRuido, estadoRuido, entradaRuido, gz, gr, gh);
        System.arraycopy(estadoVoz, 0, entradaLimpieza, 0, 24);
        System.arraycopy(estadoRuido, 0, entradaLimpieza, 24, 48);
        System.arraycopy(rasgos, 0, entradaLimpieza, 72, 42);
        calcularGru(gruLimpieza, estadoLimpieza, entradaLimpieza, gz, gr, gh);
        calcularDensa(salidaGanancias, ganancias, estadoLimpieza);
    }

    private void reforzarTono() {
        float[] r = new float[BANDAS];
        for (int i = 0; i < BANDAS; i++) {
            float g = ganancias[i];
            if (exp[i] > g) {
                r[i] = 1;
            } else {
                r[i] = (float) (exp[i] * exp[i] * (1 - g * g)
                        / (.001 + g * g * (1 - exp[i] * exp[i])));
            }
            r[i] = (float) Math.sqrt(Math.min(1, Math.max(0, r[i])));
            r[i] *= (float) Math.sqrt(ex[i] / (1e-8 + ep[i]));
        }
        repartirPorFrecuencia(porFrecuencia, r);
        for (int i = 0; i < FRECUENCIAS; i++) {
            xr[i] += porFrecuencia[i] * pr[i];
            xi[i] += porFrecuencia[i] * pi[i];
        }
        float[] nueva = new float[BANDAS];
        correlacionPorBanda(nueva, xr, xi, xr, xi);
        for (int i = 0; i < BANDAS; i++) r[i] = (float) Math.sqrt(ex[i] / (1e-8 + nueva[i]));
        repartirPorFrecuencia(porFrecuencia, r);
        for (int i = 0; i < FRECUENCIAS; i++) {
            xr[i] *= porFrecuencia[i];
            xi[i] *= porFrecuencia[i];
        }
    }

    /**
     * Limpia un cuadro de 480 muestras. entrada y salida pueden ser el mismo arreglo. Devuelve la
     * probabilidad de que haya voz, de 0 a 1.
     */
    float procesar(float[] entrada, float[] salida) {
        for (int i = 0; i < CUADRO; i++) {
            float x = entrada[i];
            float y = x + memAltos[0];
            memAltos[0] = (float) (memAltos[1] + (-2 * (double) x - (-1.99599f) * (double) y));
            memAltos[1] = (float) ((double) x - 0.99600f * (double) y);
            filtrado[i] = y;
        }
        float voz = 0;
        if (!analizar()) {
            calcularRed();
            voz = vozSal[0];
            reforzarTono();
            for (int i = 0; i < BANDAS; i++) {
                ganancias[i] = Math.max(ganancias[i], .6f * ultimas[i]);
                ultimas[i] = ganancias[i];
            }
            repartirPorFrecuencia(porFrecuencia, ganancias);
            for (int i = 0; i < FRECUENCIAS; i++) {
                xr[i] *= porFrecuencia[i];
                xi[i] *= porFrecuencia[i];
            }
        }
        destransformar(ventana, xr, xi);
        aplicarVentana(ventana);
        for (int i = 0; i < CUADRO; i++) salida[i] = ventana[i] + memSintesis[i];
        System.arraycopy(ventana, CUADRO, memSintesis, 0, CUADRO);
        return voz;
    }
}
