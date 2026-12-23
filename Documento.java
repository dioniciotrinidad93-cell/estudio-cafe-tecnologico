package com.cafetecnologico.estudio;

/**
 * Guía para fotografiar una hoja (versión 2.13). Busca la zona clara más grande de la vista previa y
 * dice cómo mover el teléfono. Todo ocurre dentro del teléfono y no usa librerías.
 */
final class Documento {

    private Documento() {}

    static final String BIEN = "Muy bien: la hoja se ve completa.";

    /** gris trae la imagen en tonos de gris (0 a 255), fila por fila. */
    static String consejo(int[] gris, int w, int h) {
        int n = w * h;
        int[] cuantos = new int[256];
        long suma = 0;
        for (int i = 0; i < n; i++) {
            cuantos[gris[i]]++;
            suma += gris[i];
        }
        if (suma / n < 45) return "Hay muy poca luz. Enciende la luz o acércate a una ventana.";

        // Umbral de Otsu: el que mejor separa lo claro de lo oscuro.
        long sumaBajo = 0;
        int bajo = 0;
        int umbral = 128;
        double mejor = 0;
        double diferencia = 0;
        for (int t = 0; t < 256; t++) {
            bajo += cuantos[t];
            sumaBajo += (long) t * cuantos[t];
            if (bajo == 0) continue;
            int alto = n - bajo;
            if (alto == 0) break;
            double mb = sumaBajo / (double) bajo;
            double ma = (suma - sumaBajo) / (double) alto;
            double v = (double) bajo * alto * (ma - mb) * (ma - mb);
            if (v > mejor) {
                mejor = v;
                umbral = t;
                diferencia = ma - mb;
            }
        }
        String sinBordes = "No distingo los bordes de la hoja. Si el teléfono está muy cerca, súbelo; "
                + "y pon la hoja sobre una superficie oscura.";
        if (diferencia < 35) return sinBordes;

        // La zona clara más grande, uniendo puntos vecinos.
        boolean[] visto = new boolean[n];
        int[] pila = new int[n];
        int area = 0;
        int izq = 0;
        int der = 0;
        int arr = 0;
        int aba = 0;
        for (int i = 0; i < n; i++) {
            if (visto[i] || gris[i] <= umbral) continue;
            int tope = 0;
            pila[tope++] = i;
            visto[i] = true;
            int a = 0;
            int x0 = w;
            int x1 = 0;
            int y0 = h;
            int y1 = 0;
            while (tope > 0) {
                int p = pila[--tope];
                int x = p % w;
                int y = p / w;
                a++;
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                y0 = Math.min(y0, y);
                y1 = Math.max(y1, y);
                int[] vecinos = {x > 0 ? p - 1 : -1, x < w - 1 ? p + 1 : -1,
                    y > 0 ? p - w : -1, y < h - 1 ? p + w : -1};
                for (int q : vecinos) {
                    if (q >= 0 && !visto[q] && gris[q] > umbral) {
                        visto[q] = true;
                        pila[tope++] = q;
                    }
                }
            }
            if (a > area) {
                area = a;
                izq = x0;
                der = x1;
                arr = y0;
                aba = y1;
            }
        }
        if (area < n / 12) return sinBordes;

        int mx = Math.max(1, w / 50);
        int my = Math.max(1, h / 50);
        boolean tocaIzq = izq < mx;
        boolean tocaDer = der >= w - mx;
        boolean tocaArr = arr < my;
        boolean tocaAba = aba >= h - my;
        if ((tocaIzq && tocaDer) || (tocaArr && tocaAba)) {
            return "Muy cerca: la hoja no cabe. Sube un poco el teléfono.";
        }
        if (tocaIzq) return "La hoja se corta por la izquierda. Mueve el teléfono a la izquierda.";
        if (tocaDer) return "La hoja se corta por la derecha. Mueve el teléfono a la derecha.";
        if (tocaArr) return "La hoja se corta por arriba. Mueve el teléfono hacia adelante.";
        if (tocaAba) return "La hoja se corta por abajo. Mueve el teléfono hacia ti.";
        double caja = (double) (der - izq + 1) * (aba - arr + 1);
        if (caja < n * 0.30) return "Muy lejos. Baja un poco el teléfono.";
        if (area < caja * 0.70) return "La hoja se ve torcida. Gira un poco la hoja o el teléfono.";
        return BIEN;
    }
}
