package app.cap.perso;
import android.accounts.Account;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.CalendarContract.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Lecture et écriture dans l'agenda Google du téléphone. Cap ne supprime que ce que Cap a écrit. */
final class Agenda {
  private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
  private static String comptes() { return BuildConfig.DEBUG ? "(" + Calendars.ACCOUNT_TYPE + " IN ('com.google','LOCAL'))" : "(" + Calendars.ACCOUNT_TYPE + "='com.google')"; }
  private static SimpleDateFormat f(String p, TimeZone z) { SimpleDateFormat s = new SimpleDateFormat(p, Locale.ROOT); s.setTimeZone(z); return s; }
  static String liste(Context c) throws JSONException {
    JSONArray r = new JSONArray();
    try (Cursor q = c.getContentResolver().query(Calendars.CONTENT_URI, new String[]{Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.IS_PRIMARY, Calendars.OWNER_ACCOUNT}, comptes() + " AND " + Calendars.CALENDAR_ACCESS_LEVEL + ">=" + Calendars.CAL_ACCESS_CONTRIBUTOR + " AND " + Calendars.SYNC_EVENTS + "=1", null, Calendars.IS_PRIMARY + " DESC"))
    { while (q != null && q.moveToNext()) r.put(new JSONObject().put("id", q.getLong(0)).put("name", q.getString(1)).put("acc", q.getString(2)).put("p", q.getInt(3) == 1 || Objects.equals(q.getString(2), q.getString(4)) ? 1 : 0)); }
    return r.toString();
  }
  static String lire(Context c, long a, long b) throws JSONException {
    JSONArray r = new JSONArray(); Uri.Builder u = Instances.CONTENT_URI.buildUpon(); ContentUris.appendId(u, a); ContentUris.appendId(u, b);
    try (Cursor q = c.getContentResolver().query(u.build(), new String[]{Instances.EVENT_ID, Instances.BEGIN, Instances.END, Instances.TITLE, Instances.EVENT_LOCATION, Instances.ALL_DAY}, comptes() + " AND " + Instances.VISIBLE + "=1 AND (" + Instances.STATUS + " IS NULL OR " + Instances.STATUS + "<>" + Events.STATUS_CANCELED + ")", null, Instances.BEGIN))
    { while (q != null && q.moveToNext() && r.length() < 3000) r.put(new JSONObject().put("e", q.getLong(0)).put("b", q.getLong(1)).put("z", q.getLong(2)).put("t", q.getString(3)).put("l", q.getString(4)).put("ad", q.getInt(5))); }
    return r.toString();
  }
  private static String regle(String rep, int jour) { return switch (rep) { case "jour" -> "FREQ=DAILY"; case "sem" -> "FREQ=WEEKLY"; case "mois" -> jour == 31 ? "FREQ=MONTHLY;BYMONTHDAY=-1" : "FREQ=MONTHLY"; case "an" -> "FREQ=YEARLY"; default -> null; }; }
  static long poser(Context c, JSONObject o) throws Exception {
    ContentResolver cr = c.getContentResolver(); String d = o.getString("d"), h = o.optString("h"), t = o.getString("t"); boolean jour = h.isEmpty(); TimeZone tz = jour ? UTC : TimeZone.getDefault();
    long s = f("yyyy-MM-dd HH:mm", tz).parse(d + " " + (jour ? "00:00" : h)).getTime(); String r = regle(o.optString("rep"), Integer.parseInt(d.substring(8)));
    ContentValues v = new ContentValues(); v.put(Events.TITLE, t); v.put(Events.DTSTART, s); v.put(Events.EVENT_TIMEZONE, tz.getID()); v.put(Events.ALL_DAY, jour ? 1 : 0); v.put(Events.CUSTOM_APP_PACKAGE, c.getPackageName());
    if (r == null) { v.put(Events.DTEND, s + (jour ? 86400_000L : 3600_000L)); v.putNull(Events.DURATION); v.putNull(Events.RRULE); v.putNull(Events.EXDATE); }
    else { v.put(Events.DURATION, jour ? "P1D" : "PT1H"); v.putNull(Events.DTEND); v.put(Events.RRULE, r); JSONArray x = o.optJSONArray("ex"); StringBuilder e = new StringBuilder(); for (int i = 0; x != null && i < x.length(); i++) { long k = f("yyyy-MM-dd HH:mm", tz).parse(x.getString(i) + " " + (jour ? "00:00" : h)).getTime(); if (e.length() > 0) e.append(','); e.append(f("yyyyMMdd'T'HHmmss'Z'", UTC).format(new Date(k))); } if (e.length() > 0) v.put(Events.EXDATE, e.toString()); else v.putNull(Events.EXDATE); }
    long id = o.optLong("id");
    if (id > 0) { cr.update(ContentUris.withAppendedId(Events.CONTENT_URI, id), v, null, null); return id; }
    long cal = o.getLong("cal");
    try (Cursor q = cr.query(Events.CONTENT_URI, new String[]{Events._ID}, Events.CALENDAR_ID + "=? AND " + Events.TITLE + "=? AND " + Events.DTSTART + "=? AND " + Events.DELETED + "=0", new String[]{"" + cal, t, "" + s}, null)) { if (q != null && q.moveToFirst()) { id = q.getLong(0); noter(c, id); return id; } }
    v.put(Events.CALENDAR_ID, cal); v.put(Events.HAS_ALARM, 0); Uri u = cr.insert(Events.CONTENT_URI, v); if (u == null) return 0; id = ContentUris.parseId(u); noter(c, id); return id;
  }
  static String voir(Context c, long id) throws JSONException {
    try (Cursor q = c.getContentResolver().query(ContentUris.withAppendedId(Events.CONTENT_URI, id), new String[]{Events.TITLE, Events.DTSTART, Events.ALL_DAY, Events.RRULE, Events.DELETED, Events.STATUS}, null, null, null)) {
      if (q == null || !q.moveToFirst() || q.getInt(4) == 1 || !q.isNull(5) && q.getInt(5) == Events.STATUS_CANCELED) return "";
      boolean j = q.getInt(2) == 1; TimeZone z = j ? UTC : TimeZone.getDefault(); Date s = new Date(q.getLong(1)); String r = q.getString(3), k = "";
      if (r != null && !r.isEmpty()) { k = r.contains("DAILY") ? "jour" : r.contains("WEEKLY") ? "sem" : r.contains("MONTHLY") ? "mois" : r.contains("YEARLY") ? "an" : "x"; if (r.contains("COUNT=") || r.contains("UNTIL=") || r.matches(".*INTERVAL=([2-9]|1\\d).*") || r.matches(".*BYDAY=[^;]*,.*") || !k.equals("sem") && r.contains("BYDAY=")) k = "x"; }
      return new JSONObject().put("t", q.isNull(0) || q.getString(0).isBlank() ? "Sans titre" : q.getString(0)).put("d", f("yyyy-MM-dd", z).format(s)).put("h", j ? "" : f("HH:mm", z).format(s)).put("rep", k).toString();
    }
  }
  private static void noter(Context c, long id) { SharedPreferences p = Rappels.pref(c); Set<String> s = new HashSet<>(p.getStringSet("crees", Set.of())); if (s.add("" + id)) p.edit().putStringSet("crees", s).apply(); }
  static int retirer(Context c, long id) {
    SharedPreferences p = Rappels.pref(c); Set<String> s = new HashSet<>(p.getStringSet("crees", Set.of())); int n;
    if (s.remove("" + id)) { n = c.getContentResolver().delete(ContentUris.withAppendedId(Events.CONTENT_URI, id), null, null); p.edit().putStringSet("crees", s).apply(); }
    else n = c.getContentResolver().delete(Events.CONTENT_URI, Events._ID + "=? AND " + Events.CUSTOM_APP_PACKAGE + "=?", new String[]{"" + id, c.getPackageName()});
    return n;
  }
  static void actualiser(Context c) {
    try (Cursor q = c.getContentResolver().query(Calendars.CONTENT_URI, new String[]{Calendars.ACCOUNT_NAME, Calendars.ACCOUNT_TYPE}, Calendars.ACCOUNT_TYPE + "='com.google'", null, null)) { Set<String> vu = new HashSet<>(); Bundle b = new Bundle(); b.putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true); while (q != null && q.moveToNext()) if (vu.add(q.getString(0))) ContentResolver.requestSync(new Account(q.getString(0), q.getString(1)), CalendarContract.AUTHORITY, b); } catch (Exception ignore) { }
  }
}
