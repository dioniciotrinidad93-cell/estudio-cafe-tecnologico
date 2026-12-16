package com.cafetecnologico.estudio;

/**
 * Cambia la cantidad de muestras por segundo de un sonido mono (versión 2.6), por tramos y sin
 * retraso: la muestra 0 de la salida corresponde a la muestra 0 de la entrada. Usa un filtro
 * sinc con ventana de Blackman.
 */
final class Remuestreo {

    private static final int LADO = 24;

    private final int sube;
    private final int baja;
    private final int lado;
    private final float[][] filtros;
    private float[] guardado = new float[1 << 14];
    private long inicio; // muestra de entrada que ocupa guardado[0]
    private int cuantos;
    private long siguiente; // próxima muestra de salida
    private float[] salida = new float[1 << 14];

    Remuestreo(int hzEntrada, int hzSalida) {
        int a = hzEntrada;
        int b = hzSalida;
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        sube = hzSalida / a;
        baja = hzEntrada / a;
        double corte = 0.94 * Math.min(1.0, (double) sube / baja);
        lado = (int) Math.ceil(LADO / Math.min(1.0, (double) sube / baja));
        filtros = new float[sube][2 * lado];
        for (int f = 0; f < sube; f++) {
            double suma = 0;
            for (int k = 0; k < 2 * lado; k++) {
                double d = k - lado + 1 - (double) f / sube;
                double s = d == 0 ? corte : Math.sin(Math.PI * corte * d) / (Math.PI * d);
                double u = (d + lado) / (2.0 * lado);
                double v = u <= 0 || u >= 1 ? 0
                        : 0.42 - 0.5 * Math.cos(2 * Math.PI * u) + 0.08 * Math.cos(4 * Math.PI * u);
                filtros[f][k] = (float) (s * v);
                suma += s * v;
            }
            for (int k = 0; k < 2 * lado; k++) filtros[f][k] /= (float) suma;
        }
    }

    /** El arreglo con el resultado de la última llamada a convertir. */
    float[] salida() {
        return salida;
    }

    /** Recibe n muestras y devuelve cuántas quedaron listas en salida(). */
    int convertir(float[] entrada, int n) {
        if (cuantos + n > guardado.length) {
            float[] mas = new float[(cuantos + n) * 2];
            System.arraycopy(guardado, 0, mas, 0, cuantos);
            guardado = mas;
        }
        System.arraycopy(entrada, 0, guardado, cuantos, n);
        cuantos += n;
        int hechas = 0;
        while (true) {
            long pos = siguiente * baja;
            long i = pos / sube;
            int fase = (int) (pos % sube);
            if (i + lado >= inicio + cuantos) break;
            float[] f = filtros[fase];
            float s = 0;
            for (int k = 0; k < 2 * lado; k++) {
                long j = i - lado + 1 + k - inicio;
                if (j >= 0) s += f[k] * guardado[(int) j];
            }
            if (hechas == salida.length) {
                float[] mas = new float[hechas * 2];
                System.arraycopy(salida, 0, mas, 0, hechas);
                salida = mas;
            }
            salida[hechas++] = s;
            siguiente++;
        }
        long sobra = siguiente * baja / sube - lado - inicio;
        if (sobra > 0) {
            int q = (int) Math.min(sobra, cuantos);
            System.arraycopy(guardado, q, guardado, 0, cuantos - q);
            cuantos -= q;
            inicio += q;
        }
        return hechas;
    }
}
