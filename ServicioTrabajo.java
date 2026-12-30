package com.cafetecnologico.estudio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * Deja que un trabajo largo, como separar pistas, siga mientras usas otras aplicaciones (versión
 * 2.18, sugerencia de Style). El trabajo lo hace la pantalla; este servicio en primer plano solo
 * pone un aviso visible para que Android no detenga la aplicación.
 */
public class ServicioTrabajo extends Service {

    private static final String CANAL = "trabajo";
    private static final String CANAL_FIN = "trabajo_listo";
    private static final int ID_AVISO = 8;
    private static final int ID_FIN = 9;

    // Todo esto se usa solo desde el hilo principal.
    private static ServicioTrabajo activo;
    private static boolean parar;
    private static String titulo = "";
    private static int avance;

    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final Runnable apagar = () -> {
        stopForeground(STOP_FOREGROUND_REMOVE);
        activo = null;
        stopSelf();
    };

    static void iniciar(Context c, String nombre) {
        titulo = nombre;
        avance = 0;
        parar = false;
        quitarFin(c);
        if (activo != null) {
            // Ya está en primer plano: un trabajo que sigue a otro solo cambia el aviso.
            activo.reloj.removeCallbacks(activo.apagar);
            activo.mostrar();
            return;
        }
        try {
            c.startForegroundService(new Intent(c, ServicioTrabajo.class));
        } catch (Exception e) {
            // sin servicio, el trabajo sigue como antes, con la aplicación a la vista
            Registro.error("iniciar el trabajo en segundo plano", e);
        }
    }

    static void avance(int pct) {
        avance = pct;
        if (activo != null && !parar) activo.mostrar();
    }

    /** Se apaga unos segundos después, por si enseguida empieza otro trabajo. */
    static void terminar() {
        parar = true;
        if (activo != null) {
            activo.reloj.removeCallbacks(activo.apagar);
            activo.reloj.postDelayed(activo.apagar, 3000);
        }
    }

    static void avisarFin(Context c, String texto) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CANAL_FIN, "Trabajo terminado",
                    NotificationManager.IMPORTANCE_DEFAULT));
            nm.notify(ID_FIN, new Notification.Builder(c, CANAL_FIN)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle("Estudio Café Tecnológico")
                    .setContentText(texto)
                    .setContentIntent(volver(c))
                    .setAutoCancel(true)
                    .build());
        } catch (Exception ignorada) {
            // el aviso es un extra
        }
    }

    static void quitarFin(Context c) {
        try {
            c.getSystemService(NotificationManager.class).cancel(ID_FIN);
        } catch (Exception ignorada) {
            // nada
        }
    }

    private static PendingIntent volver(Context c) {
        Intent abrir = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 1, abrir,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private Notification aviso() {
        return new Notification.Builder(this, CANAL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(titulo)
                .setContentText("Avance: " + avance + " por ciento. Puedes usar otras aplicaciones.")
                .setContentIntent(volver(this))
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .build();
    }

    private void mostrar() {
        try {
            getSystemService(NotificationManager.class).notify(ID_AVISO, aviso());
        } catch (Exception ignorada) {
            // nada
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationChannel canal = new NotificationChannel(CANAL, "Trabajo en curso",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(canal);
        try {
            startForeground(ID_AVISO, aviso(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } catch (Exception e) {
            Registro.error("poner el trabajo en primer plano", e);
            stopSelf();
            return START_NOT_STICKY;
        }
        activo = this;
        if (parar) terminar();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        reloj.removeCallbacks(apagar);
        if (activo == this) activo = null;
        super.onDestroy();
    }
}
