package com.cafetecnologico.estudio;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.media.CamcorderProfile;
import android.media.MediaRecorder;
import android.media.ExifInterface;
import android.media.FaceDetector;

import java.io.ByteArrayInputStream;
import java.io.File;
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
    private int id;
    private int orientacion;
    private MediaRecorder grabador;
    private File archivo;

    /** Para qué se abre la cámara (versión 2.13). */
    static final int FOTO = 0;
    static final int VIDEO = 1;
    static final int DOCUMENTO = 2;

    /** Lo más largo que se graba de una vez. */
    static final int MAX_MINUTOS = 10;

    boolean abierta() {
        return camara != null;
    }

    /** Verdadero mientras se está tomando una foto. */
    boolean ocupada() {
        return ocupada;
    }

    /** Abre la cámara pedida sobre la superficie. giroPantalla es 0, 90, 180 o 270. */
    void abrir(SurfaceTexture superficie, boolean quieroFrontal, int giroPantalla, int modo)
            throws Exception {
        cerrar();
        Camera.CameraInfo info = new Camera.CameraInfo();
        int total = Camera.getNumberOfCameras();
        if (total == 0) throw new Exception("Este teléfono no tiene cámara disponible.");
        id = numero(quieroFrontal);
        Camera.getCameraInfo(id, info);
        orientacion = info.orientation;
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
            Camera.Size foto = elegir(p.getSupportedPictureSizes(), modo == DOCUMENTO ? 3300 : 2600);
            if (modo == VIDEO) {
                CamcorderProfile perfil = perfil(id);
                for (Camera.Size s : p.getSupportedPreviewSizes()) {
                    if (s.width == perfil.videoFrameWidth && s.height == perfil.videoFrameHeight) {
                        vista = s;
                    }
                }
                p.setRecordingHint(true);
            }
            p.setPreviewSize(vista.width, vista.height);
            p.setPictureSize(foto.width, foto.height);
            p.setRotation(frontal ? (info.orientation + giroPantalla) % 360
                    : (info.orientation - giroPantalla + 360) % 360);
            List<String> enfoques = p.getSupportedFocusModes();
            String enfoque = modo == VIDEO ? Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO
                    : Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE;
            if (enfoques != null && enfoques.contains(enfoque)) p.setFocusMode(enfoque);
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

    private static int numero(boolean frontal) {
        Camera.CameraInfo info = new Camera.CameraInfo();
        int lado = frontal ? Camera.CameraInfo.CAMERA_FACING_FRONT
                : Camera.CameraInfo.CAMERA_FACING_BACK;
        for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
            Camera.getCameraInfo(i, info);
            if (info.facing == lado) return i;
        }
        return 0;
    }

    /** 720p si el teléfono lo tiene; si no, 480p o lo mejor que ofrezca. */
    private static CamcorderProfile perfil(int id) {
        if (CamcorderProfile.hasProfile(id, CamcorderProfile.QUALITY_720P)) {
            return CamcorderProfile.get(id, CamcorderProfile.QUALITY_720P);
        }
        if (CamcorderProfile.hasProfile(id, CamcorderProfile.QUALITY_480P)) {
            return CamcorderProfile.get(id, CamcorderProfile.QUALITY_480P);
        }
        return CamcorderProfile.get(id, CamcorderProfile.QUALITY_HIGH);
    }

    /** Alto entre ancho de la vista con el teléfono en vertical. */
    static float proporcion(boolean frontal, int modo) {
        if (modo == VIDEO) {
            try {
                CamcorderProfile p = perfil(numero(frontal));
                return (float) p.videoFrameWidth / p.videoFrameHeight;
            } catch (Exception e) {
                return 16f / 9f;
            }
        }
        return 4f / 3f;
    }

    /** Enciende o apaga la luz continua. Devuelve false si esta cámara no la tiene. */
    boolean luz(boolean encendida) {
        if (camara == null) return false;
        try {
            Camera.Parameters p = camara.getParameters();
            List<String> modos = p.getSupportedFlashModes();
            if (modos == null || !modos.contains(Camera.Parameters.FLASH_MODE_TORCH)) return false;
            p.setFlashMode(encendida ? Camera.Parameters.FLASH_MODE_TORCH
                    : Camera.Parameters.FLASH_MODE_OFF);
            camara.setParameters(p);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    boolean grabando() {
        return grabador != null;
    }

    /** Empieza a grabar video con sonido en salida. alLimite se llama al cumplir el máximo. */
    void grabar(File salida, int giroPantalla, final Runnable alLimite) throws Exception {
        if (camara == null || grabador != null) throw new Exception("La cámara no está lista.");
        MediaRecorder r = new MediaRecorder();
        try {
            camara.unlock();
            r.setCamera(camara);
            r.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            r.setVideoSource(MediaRecorder.VideoSource.CAMERA);
            r.setProfile(perfil(id));
            r.setOutputFile(salida.getAbsolutePath());
            r.setOrientationHint(frontal ? (orientacion + giroPantalla) % 360
                    : (orientacion - giroPantalla + 360) % 360);
            r.setMaxDuration(MAX_MINUTOS * 60 * 1000);
            r.setOnInfoListener((mr, que, extra) -> {
                if (que == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) alLimite.run();
            });
            r.prepare();
            r.start();
        } catch (Exception e) {
            r.release();
            salida.delete();
            try {
                camara.lock();
            } catch (Exception ignorada) {
                // nada
            }
            throw new Exception("No pude empezar a grabar. Puede que otra aplicación esté usando la "
                    + "cámara o el micrófono.");
        }
        grabador = r;
        archivo = salida;
    }

    /** Termina la grabación. Devuelve el archivo, o null si no quedó nada que guardar. */
    File terminarGrabacion() {
        if (grabador == null) return null;
        File f = archivo;
        try {
            grabador.stop();
        } catch (RuntimeException e) {
            // Pasa cuando se detiene antes de que haya un cuadro grabado.
            f.delete();
            f = null;
        }
        grabador.release();
        grabador = null;
        try {
            camara.lock();
        } catch (Exception ignorada) {
            // nada
        }
        return f;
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
        terminarGrabacion();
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

    /**
     * Versión 2.15: la vibración que corresponde a cada consejo, en milisegundos de pausa y de
     * zumbido alternados.
     */
    static long[] vibracion(String consejo) {
        if (consejo.startsWith("Mueve el teléfono un poco a la izquierda")) return VIBRAS[0];
        if (consejo.startsWith("Mueve el teléfono un poco a la derecha")) return VIBRAS[1];
        if (consejo.startsWith("Sube")) return VIBRAS[2];
        if (consejo.startsWith("Baja")) return VIBRAS[3];
        if (consejo.startsWith("Muy cerca")) return VIBRAS[4];
        if (consejo.startsWith("Muy lejos")) return VIBRAS[5];
        if (consejo.startsWith("No veo")) return VIBRAS[6];
        return VIBRAS[7];
    }

    static final long[][] VIBRAS = {
        {0, 90},
        {0, 90, 150, 90},
        {0, 90, 150, 90, 150, 90},
        {0, 500},
        {0, 500, 200, 500},
        {0, 90, 150, 500},
        {0, 500, 200, 500, 200, 500},
        {0, 500, 150, 90}
    };

    static final String[] VIBRAS_NOMBRE = {
        "Mover a la izquierda: un toque corto",
        "Mover a la derecha: dos toques cortos",
        "Subir el teléfono: tres toques cortos",
        "Bajar el teléfono: un toque largo",
        "Alejar el teléfono: dos toques largos",
        "Acercar el teléfono: uno corto y uno largo",
        "No veo el rostro: tres toques largos",
        "Ya estás bien: uno largo y uno corto"
    };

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
