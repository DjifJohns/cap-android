package app.cap.perso;
import android.content.*;
/** Relance les rappels après un redémarrage, une mise à jour ou un changement d'heure. */
public final class Reveil extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) { if (i.getAction() != null) Rappels.passer(c); }
}
