package id.takmir.tv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Membuka TV Masjid otomatis saat TV menyala. (Android 10+ bisa meminta izin "Tampil di atas aplikasi lain".) */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Intent i = new Intent(c, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignore) { }
    }
}
