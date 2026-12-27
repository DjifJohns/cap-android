package app.cap.perso;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.media.*;
import android.os.Build;
import org.json.*;
import java.util.*;

/** Programme et affiche les rappels. La liste vient de l'app, les alarmes sont relancées après un redémarrage. */
final class Rappels {
  static final int EN_LIGNE = 8;
  static SharedPreferences pref(Context c) { return c.getSharedPreferences("cap", Context.MODE_PRIVATE); }
  static void canaux(Context c) {
    NotificationManager n = c.getSystemService(NotificationManager.class);
    NotificationChannel a = new NotificationChannel("son", "Rappels avec sonnerie", NotificationManager.IMPORTANCE_HIGH);
    a.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build()); a.enableVibration(true); a.setVibrationPattern(new long[]{0, 300, 150, 300});
    NotificationChannel b = new NotificationChannel("vib", "Rappels en vibration", NotificationManager.IMPORTANCE_HIGH); b.setSound(null, null); b.enableVibration(true); b.setVibrationPattern(new long[]{0, 300, 150, 300});
    NotificationChannel d = new NotificationChannel("mut", "Rappels silencieux", NotificationManager.IMPORTANCE_LOW); d.setSound(null, null); d.enableVibration(false);
    n.createNotificationChannels(List.of(a, b, d));
  }
  private static JSONObject lire(Context c) { try { String s = Coffre.lire(c, "rappels.dat"); if (!s.isEmpty()) return new JSONObject(s); } catch (Exception ignore) { } return new JSONObject(); }
  /** Nouvelle liste : on affiche d'abord ce qui était dû, puis on remplace en gardant les reports de 10 minutes. */
  static synchronized void remplacer(Context c, String json) throws Exception {
    passer(c); JSONObject n = new JSONObject(json), v = lire(c); JSONArray z = v.optJSONArray("Z"); if (z != null) n.put("Z", z);
    Coffre.ecrire(c, "rappels.dat", n.toString()); armer(c, n);
  }
  private static List<JSONObject> tous(JSONObject o) { List<JSONObject> r = new ArrayList<>(); for (String k : new String[]{"L", "Z"}) { JSONArray a = o.optJSONArray(k); if (a != null) for (int i = 0; i < a.length(); i++) r.add(a.optJSONObject(i)); } return r; }
  /** Affiche tout ce qui est échu depuis le dernier passage (au plus 12 heures de retard). */
  static synchronized int passer(Context c) {
    long now = System.currentTimeMillis(); SharedPreferences p = pref(c); long last = Math.min(p.getLong("last", now), now), min = Math.max(last, now - 12 * 3600_000L); JSONObject o = lire(c); int n = 0;
    for (JSONObject x : tous(o)) { long at = x.optLong("at"); if (at > min && at <= now) { montrer(c, x, o.optString("son", "son")); n++; } }
    p.edit().putLong("last", now).commit();
    JSONArray z = o.optJSONArray("Z"); if (z != null && z.length() > 0) { JSONArray r = new JSONArray(); for (int i = 0; i < z.length(); i++) if (z.optJSONObject(i).optLong("at") > now) r.put(z.optJSONObject(i)); if (r.length() != z.length()) try { o.put("Z", r); Coffre.ecrire(c, "rappels.dat", o.toString()); } catch (Exception ignore) { } }
    armer(c, o); return n;
  }
  static boolean exact(Context c) { return Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms(); }
  private static void armer(Context c, JSONObject o) {
    long now = System.currentTimeMillis(); TreeSet<Long> s = new TreeSet<>(); for (JSONObject x : tous(o)) if (x.optLong("at") > now) s.add(x.optLong("at"));
    AlarmManager a = c.getSystemService(AlarmManager.class); Iterator<Long> it = s.iterator();
    for (int i = 0; i < EN_LIGNE; i++) {
      PendingIntent q = PendingIntent.getBroadcast(c, 100 + i, new Intent(c, Alarme.class).setAction("sonner"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      if (!it.hasNext()) { a.cancel(q); continue; } long t = it.next();
      try { if (exact(c)) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, q); else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, q); } catch (SecurityException e) { a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, q); }
    }
  }
  static int num(String k) { return k.hashCode() & 0x7fffffff; }
  private static PendingIntent geste(Context c, String act, JSONObject x) { return PendingIntent.getBroadcast(c, num(act + x.optString("k")), new Intent(c, Alarme.class).setAction(act).setData(Uri.parse("cap:" + Uri.encode(x.optString("k")))).putExtra("x", x.toString()), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
  static void montrer(Context c, JSONObject x, String canal) {
    canaux(c); String k = x.optString("k"), go = x.optString("go");
    PendingIntent ouvrir = PendingIntent.getActivity(c, num(k), new Intent(c, MainActivity.class).setAction("ouvrir").setData(Uri.parse("cap:" + Uri.encode(k))).putExtra("go", go).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b = new Notification.Builder(c, canal).setSmallIcon(R.drawable.n_cap).setColor(0xFF2440C4).setContentTitle(x.optString("t")).setContentText(x.optString("b")).setStyle(new Notification.BigTextStyle().bigText(x.optString("b"))).setContentIntent(ouvrir).setAutoCancel(true).setShowWhen(true).setWhen(x.optLong("at")).setCategory(Notification.CATEGORY_REMINDER);
    if (x.optInt("a") == 1) b.addAction(new Notification.Action.Builder(null, x.optString("al", "Fait"), geste(c, "fait", x)).build());
    if (k.startsWith("t:") || k.startsWith("h:") || k.startsWith("e:") || k.startsWith("v:")) b.addAction(new Notification.Action.Builder(null, "Dans 10 min", geste(c, "plus", x)).build());
    c.getSystemService(NotificationManager.class).notify(num(k), b.build());
  }
  static synchronized void plusTard(Context c, JSONObject x) throws Exception { JSONObject o = lire(c); JSONArray z = o.optJSONArray("Z"); if (z == null) z = new JSONArray(); x.put("at", System.currentTimeMillis() + 600_000L); z.put(x); o.put("Z", z); Coffre.ecrire(c, "rappels.dat", o.toString()); armer(c, o); }
  static synchronized void fait(Context c, String k) throws Exception { String s = Coffre.lire(c, "faits.dat"); JSONArray a = s.isEmpty() ? new JSONArray() : new JSONArray(s); a.put(k); Coffre.ecrire(c, "faits.dat", a.toString()); }
  static synchronized String faits(Context c) { try { String s = Coffre.lire(c, "faits.dat"); if (!s.isEmpty() && !s.equals("[]")) { Coffre.ecrire(c, "faits.dat", "[]"); return s; } } catch (Exception ignore) { } return "[]"; }
}
