package com.cafetecnologico.estudio;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.media.ExifInterface;
import android.media.FaceDetector;

import java.io.ByteArrayInputStream;
import java.util.List;

/**
 * La cámara de Estudio (versión 2.12) con la guía para selfie. El rostro se busca con el detector
 * que ya trae Android, dentro del teléfono: ninguna imagen sale de él y no añade peso a la
 * aplicación. Usa la interfaz de cámara clásica de Android, que funciona en todos los teléfonos.
 */
@SuppressWarnings("deprecation")
final class Camara {

    /** Recibe la foto ya derecha, o null si no se pudo tomar. */
    interface Foto {
        void lista(Bitmap foto);
    }

    private Camera camara;
    private boolean frontal;
    private boolean ocupada = false;

    boolean abierta() {
        return camara != null;
    }

    /** Verdadero mientras se está tomando una foto. */
    boolean ocupada() {
        return ocupada;
    }

    /** Abre la cámara pedida sobre la superficie. giroPantalla es 0, 90, 180 o 270. */
    void abrir(SurfaceTexture superficie, boolean quieroFrontal, int giroPantalla) throws Exception {
        cerrar();
        Camera.CameraInfo info = new Camera.CameraInfo();
        int total = Camera.getNumberOfCameras();
        if (total == 0) throw new Exception("Este teléfono no tiene cámara disponible.");
        int id = 0;
        int lado = quieroFrontal ? Camera.CameraInfo.CAMERA_FACING_FRONT
                : Camera.CameraInfo.CAMERA_FACING_BACK;
        for (int i = 0; i < total; i++) {
            Camera.getCameraInfo(i, info);
            if (info.facing == lado) {
                id = i;
                break;
            }
        }
        Camera.getCameraInfo(id, info);
        frontal = info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT;
        Camera c;
        try {
            c = Camera.open(id);
        } catch (Exception e) {
            throw new Exception("No pude abrir la cámara. Puede que otra aplicación la esté usando.");
        }
        try {
            Camera.Parameters p = c.getParameters();
            Camera.Size vista = elegir(p.getSupportedPreviewSizes(), 1280);
            Camera.Size foto = elegir(p.getSupportedPictureSizes(), 2600);
            p.setPreviewSize(vista.width, vista.height);
            p.setPictureSize(foto.width, foto.height);
            p.setRotation(frontal ? (info.orientation + giroPantalla) % 360
                    : (info.orientation - giroPantalla + 360) % 360);
            List<String> enfoques = p.getSupportedFocusModes();
            if (enfoques != null
                    && enfoques.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            }
            c.setParameters(p);
            int giro = frontal ? (360 - (info.orientation + giroPantalla) % 360) % 360
                    : (info.orientation - giroPantalla + 360) % 360;
            c.setDisplayOrientation(giro);
            c.setPreviewTexture(superficie);
            c.startPreview();
        } catch (Exception e) {
            c.release();
            throw new Exception("No pude encender la cámara en este teléfono.");
        }
        camara = c;
    }

    /** El tamaño más grande con forma 4 a 3 que no pase de maximo; si no hay, el primero. */
    private static Camera.Size elegir(List<Camera.Size> l, int maximo) {
        Camera.Size mejor = null;
        for (Camera.Size s : l) {
            if (Math.abs(s.width * 3 - s.height * 4) > s.height / 10) continue;
            if (s.width > maximo) continue;
            if (mejor == null || s.width > mejor.width) mejor = s;
        }
        return mejor != null ? mejor : l.get(0);
    }

    void cerrar() {
        ocupada = false;
        if (camara == null) return;
        try {
            camara.stopPreview();
        } catch (Exception ignorada) {
            // nada
        }
        camara.release();
        camara = null;
    }

    void tomar(final Foto alTomar) {
        if (camara == null || ocupada) return;
        ocupada = true;
        try {
            camara.takePicture(null, null, (datos, c) -> {
                ocupada = false;
                alTomar.lista(enderezar(datos));
            });
        } catch (Exception e) {
            ocupada = false;
            alTomar.lista(null);
        }
    }

    private static Bitmap enderezar(byte[] datos) {
        if (datos == null) return null;
        try {
            Bitmap b = BitmapFactory.decodeByteArray(datos, 0, datos.length);
            if (b == null) return null;
            int o = new ExifInterface(new ByteArrayInputStream(datos)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int grados = o == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : o == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : o == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (grados == 0) return b;
            Matrix m = new Matrix();
            m.postRotate(grados);
            Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (r != b) b.recycle();
            return r;
        } catch (Throwable e) {
            return null;
        }
    }

    // ---------- Guía del rostro ----------

    /** Lo que se ve del rostro: centro entre los ojos y separación de los ojos, de 0 a 1. */
    static final class Rostro {
        final float x;
        final float y;
        final float ojos; // separación de los ojos respecto al ancho de la imagen

        Rostro(float x, float y, float ojos) {
            this.x = x;
            this.y = y;
            this.ojos = ojos;
        }
    }

    /** Busca un rostro de frente en un cuadro de la vista previa. Devuelve null si no lo ve. */
    static Rostro buscar(Bitmap cuadro) {
        int w = cuadro.getWidth() & ~1;
        int h = cuadro.getHeight();
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        new Canvas(b).drawBitmap(cuadro, 0, 0, null);
        FaceDetector.Face[] caras = new FaceDetector.Face[1];
        int n = new FaceDetector(w, h, 1).findFaces(b, caras);
        b.recycle();
        if (n < 1 || caras[0] == null || caras[0].confidence() < 0.4f) return null;
        PointF p = new PointF();
        caras[0].getMidPoint(p);
        return new Rostro(p.x / w, p.y / h, caras[0].eyesDistance() / w);
    }

    static final String BIEN = "Muy bien: el rostro está centrado y a buena distancia.";

    /** Qué hacer con el teléfono según dónde se ve el rostro. */
    static String consejo(Rostro r) {
        if (r == null) {
            return "No veo el rostro. Pon el teléfono de frente a la cara, con el brazo un poco "
                    + "doblado, y con buena luz.";
        }
        if (r.ojos > 0.26f) return "Muy cerca. Aleja el teléfono.";
        if (r.ojos < 0.10f) return "Muy lejos. Acerca el teléfono.";
        if (r.x < 0.38f) return "Mueve el teléfono un poco a la izquierda.";
        if (r.x > 0.62f) return "Mueve el teléfono un poco a la derecha.";
        if (r.y < 0.28f) return "Sube un poco el teléfono.";
        if (r.y > 0.58f) return "Baja un poco el teléfono.";
        return BIEN;
    }
}
