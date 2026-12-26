package app.cap.perso;
import static org.junit.Assert.*;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.*;
import android.service.notification.StatusBarNotification;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@RunWith(AndroidJUnit4.class)
public class TelephoneTest {
  Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
  @Before public void net() { for (File f : c.getFilesDir().listFiles()) if (f.isFile()) f.delete(); c.getSystemService(NotificationManager.class).cancelAll(); Rappels.pref(c).edit().clear().commit(); }
  @Test public void coffre() throws Exception {
    assertEquals("", Coffre.charger(c)); String s = "{\"t\":\"secret é 5 000 F\"}"; Coffre.garder(c, s); assertEquals(s, Coffre.charger(c));
    File f = new File(c.getFilesDir(), "cap.dat"); assertFalse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).contains("secret"));
    try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[]{12, 1, 2, 3}); } assertEquals("copie du jour", s, Coffre.charger(c));
    for (File x : c.getFilesDir().listFiles((d, n) -> n.startsWith("jour-"))) try (FileOutputStream o = new FileOutputStream(x)) { o.write(1); } assertEquals("!", Coffre.charger(c));
    char[] g = new char[2_000_000]; java.util.Arrays.fill(g, 'é'); Coffre.ecrire(c, "gros", new String(g)); assertEquals(2_000_000, Coffre.lire(c, "gros").length()); new File(c.getFilesDir(), "gros").delete();
  }
  JSONObject r(String k, long at) throws Exception { return new JSONObject().put("k", k).put("at", at).put("t", "Titre " + k).put("b", "corps").put("go", "tab:home").put("a", 1); }
  int vus() { int n = 0; for (StatusBarNotification s : c.getSystemService(NotificationManager.class).getActiveNotifications()) if ((s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) == 0) n++; return n; }
  @Test public void rappels() throws Exception {
    InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission.POST_NOTIFICATIONS");
    long now = System.currentTimeMillis(); Rappels.pref(c).edit().putLong("last", now).commit();
    Rappels.remplacer(c, new JSONObject().put("son", "vib").put("L", new JSONArray().put(r("t:1@x", now + 8000)).put(r("t:2@x", now + 3600_000))).toString()); assertEquals(0, vus());
    AlarmManager a = c.getSystemService(AlarmManager.class); assertTrue(a.canScheduleExactAlarms());
    for (int i = 0; i < 120 && vus() == 0; i++) Thread.sleep(500); assertEquals("alarme reçue", 1, vus());
    Notification n = c.getSystemService(NotificationManager.class).getActiveNotifications()[0].getNotification(); assertEquals("Titre t:1@x", n.extras.getString("android.title")); assertEquals(2, n.actions.length);
    n.actions[0].actionIntent.send(); for (int i = 0; i < 60 && vus() > 0; i++) Thread.sleep(250); assertEquals(0, vus()); assertEquals("[\"t:1@x\"]", Rappels.faits(c)); assertEquals("[]", Rappels.faits(c));
    Rappels.plusTard(c, r("t:3@x", now)); Rappels.remplacer(c, "{\"son\":\"son\",\"L\":[]}"); assertTrue("le report survit", Coffre.lire(c, "rappels.dat").contains("t:3@x"));
    now = System.currentTimeMillis(); Rappels.pref(c).edit().putLong("last", now - 3600_000).commit(); Coffre.ecrire(c, "rappels.dat", new JSONObject().put("L", new JSONArray().put(r("t:9@x", now - 60_000))).toString()); assertEquals("rattrapage après redémarrage", 1, Rappels.passer(c)); assertEquals(0, Rappels.passer(c));
  }
  @Test public void agenda() throws Exception {
    var u = InstrumentationRegistry.getInstrumentation().getUiAutomation(); u.grantRuntimePermission(c.getPackageName(), "android.permission.READ_CALENDAR"); u.grantRuntimePermission(c.getPackageName(), "android.permission.WRITE_CALENDAR");
    ContentResolver cr = c.getContentResolver(); Uri lu = Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true").appendQueryParameter(Calendars.ACCOUNT_NAME, "essai").appendQueryParameter(Calendars.ACCOUNT_TYPE, "LOCAL").build();
    cr.delete(lu, Calendars.ACCOUNT_NAME + "='essai'", null);
    ContentValues v = new ContentValues(); v.put(Calendars.ACCOUNT_NAME, "essai"); v.put(Calendars.ACCOUNT_TYPE, "LOCAL"); v.put(Calendars.OWNER_ACCOUNT, "essai"); v.put(Calendars.CALENDAR_DISPLAY_NAME, "Essai"); v.put(Calendars.CALENDAR_ACCESS_LEVEL, 700); v.put(Calendars.SYNC_EVENTS, 1); v.put(Calendars.VISIBLE, 1); v.put(Calendars.CALENDAR_COLOR, 0xff0000ff); long cal = ContentUris.parseId(cr.insert(lu, v));
    assertTrue(Agenda.liste(c).contains("Essai"));
    JSONObject e = new JSONObject().put("cal", cal).put("t", "Réunion").put("d", "2027-01-31").put("h", "09:30").put("rep", ""); long i = Agenda.poser(c, e); assertTrue(i > 0); assertEquals("pas de doublon", i, Agenda.poser(c, e));
    JSONObject x = new JSONObject(Agenda.voir(c, i)); assertEquals("2027-01-31 09:30 ", x.getString("d") + " " + x.getString("h") + " " + x.getString("rep"));
    e.put("id", i).put("rep", "mois").put("ex", new JSONArray().put("2027-03-31")); Agenda.poser(c, e); assertEquals("mois", new JSONObject(Agenda.voir(c, i)).getString("rep"));
    java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT); JSONArray L = new JSONArray(Agenda.lire(c, f.parse("2027-01-01").getTime(), f.parse("2027-06-01").getTime())); StringBuilder s = new StringBuilder(); for (int k = 0; k < L.length(); k++) s.append(f.format(new java.util.Date(L.getJSONObject(k).getLong("b")))).append(' ');
    assertEquals("fin de mois comme dans Cap", "2027-01-31 2027-02-28 2027-04-30 2027-05-31 ", s.toString());
    e.put("rep", "").put("h", ""); Agenda.poser(c, e); x = new JSONObject(Agenda.voir(c, i)); assertEquals("2027-01-31||", x.getString("d") + "|" + x.getString("h") + "|" + x.getString("rep"));
    v = new ContentValues(); v.put(Events.CALENDAR_ID, cal); v.put(Events.TITLE, "Autre"); v.put(Events.DTSTART, 1800000000000L); v.put(Events.DTEND, 1800003600000L); v.put(Events.EVENT_TIMEZONE, "UTC"); long z = ContentUris.parseId(cr.insert(Events.CONTENT_URI, v));
    Agenda.retirer(c, z); assertFalse("Cap ne touche pas aux autres", Agenda.voir(c, z).isEmpty()); Rappels.pref(c).edit().clear().commit(); assertEquals("reconnu par sa marque", 1, Agenda.retirer(c, i)); assertEquals("", Agenda.voir(c, i)); e.remove("id"); i = Agenda.poser(c, e); assertEquals("reconnu par la liste", 1, Agenda.retirer(c, i)); assertEquals("", Agenda.voir(c, i)); cr.delete(lu, Calendars.ACCOUNT_NAME + "='essai'", null);
  }
  @Test public void voix() throws Exception {
    File d = Micro.preparer(c); try (org.vosk.Model m = new org.vosk.Model(d.getPath()); org.vosk.Recognizer r = new org.vosk.Recognizer(m, 16000f); InputStream i = InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("a.wav")) { i.skip(44); byte[] b = new byte[4096]; StringBuilder s = new StringBuilder(); for (int n; (n = i.read(b)) > 0; ) if (r.acceptWaveForm(b, n)) s.append(r.getResult()); s.append(r.getFinalResult()); assertTrue(s.toString(), s.toString().contains("fournisseur")); }
  }
  /** Un service vocal muet, comme sur certains Samsung : Cap doit passer seul au micro intégré. */
  void muet(String moteur, String reglage) throws Exception {
    var i = InstrumentationRegistry.getInstrumentation(); i.getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission.RECORD_AUDIO");
    java.util.List<String> dit = java.util.Collections.synchronizedList(new java.util.ArrayList<>()); Micro[] m = new Micro[1];
    i.runOnMainSync(() -> m[0] = new Micro(c, (s, t) -> dit.add(s)) { @Override boolean reseau() { return true; } });
    long t0 = System.currentTimeMillis(); i.runOnMainSync(() -> m[0].ecouter(reglage)); for (int k = 0; k < 600 && !dit.contains("ready"); k++) Thread.sleep(250); long t1 = System.currentTimeMillis() - t0;
    android.util.Log.i("CapT", moteur + " " + dit + " " + t1 + " ms"); assertTrue(dit.toString(), dit.contains("ready")); assertEquals("[again, ready]", dit.toString()); assertTrue("moteur noté muet", Rappels.pref(c).contains("muet-" + moteur));
    i.runOnMainSync(() -> m[0].arreter(false)); dit.clear(); i.runOnMainSync(() -> m[0].ecouter(reglage)); for (int k = 0; k < 600 && !dit.contains("ready"); k++) Thread.sleep(250); assertEquals("[ready]", dit.toString());
    i.runOnMainSync(() -> m[0].pause()); assertEquals("[ready, none]", dit.toString());
  }
  @Test public void microMuet() throws Exception { muet("tel", "auto"); }
}
