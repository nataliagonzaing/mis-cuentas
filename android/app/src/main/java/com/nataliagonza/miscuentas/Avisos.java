package com.nataliagonza.miscuentas;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Programa y muestra los avisos de vencimiento. Guarda solo el texto y la hora, nunca importes. */
public class Avisos extends BroadcastReceiver {
    private static final int MAXIMO = 60;
    private static final String CANAL = "vencimientos";

    @Override
    public void onReceive(Context c, Intent i) {
        String texto = i.getStringExtra("texto");
        if (texto != null) mostrar(c, texto);
        else programar(c, c.getSharedPreferences("avisos", 0).getString("lista", "[]")); // el celular se reinició
    }

    static void programar(Context c, String lista) {
        c.getSharedPreferences("avisos", 0).edit().putString("lista", lista).apply();
        AlarmManager reloj = c.getSystemService(AlarmManager.class);
        for (int n = 0; n < MAXIMO; n++) reloj.cancel(pendiente(c, n, null));
        try {
            JSONArray a = new JSONArray(lista);
            for (int n = 0; n < Math.min(a.length(), MAXIMO); n++) {
                JSONObject o = a.getJSONObject(n);
                long hora = o.getLong("t");
                if (hora > System.currentTimeMillis())
                    reloj.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, hora, pendiente(c, n, o.getString("x")));
            }
        } catch (JSONException e) {
            android.util.Log.w("MisCuentas", "Lista de avisos inválida", e);
        }
    }

    private static PendingIntent pendiente(Context c, int n, String texto) {
        Intent i = new Intent(c, Avisos.class).setAction("aviso");
        if (texto != null) i.putExtra("texto", texto);
        return PendingIntent.getBroadcast(c, n, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void mostrar(Context c, String texto) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(CANAL, "Vencimientos", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent abrir = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        m.notify(texto.hashCode(), new Notification.Builder(c, CANAL)
                .setSmallIcon(R.drawable.aviso)
                .setColor(0xFF10A78A)
                .setContentTitle(texto)
                .setContentText("Si ya la pagaste, marcala en la app.")
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build());
    }
}
