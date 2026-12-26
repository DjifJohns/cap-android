package app.cap.perso;
import android.app.NotificationManager;
import android.content.*;
import org.json.JSONObject;

public final class Alarme extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    String a = String.valueOf(i.getAction());
    try {
      if (a.equals("sonner")) { Rappels.passer(c); return; }
      JSONObject x = new JSONObject(i.getStringExtra("x")); String k = x.optString("k");
      c.getSystemService(NotificationManager.class).cancel(Rappels.num(k));
      if (a.equals("fait")) { Rappels.fait(c, k); MainActivity m = MainActivity.vivante; if (m != null) m.runOnUiThread(() -> m.reprise("")); } else if (a.equals("plus")) Rappels.plusTard(c, x);
    } catch (Exception e) { android.util.Log.w("Cap", "rappel", e); }
  }
}
