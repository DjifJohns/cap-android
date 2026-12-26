package app.cap.perso;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.activity.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.fragment.app.FragmentActivity;
import androidx.webkit.WebViewAssetLoader;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends FragmentActivity {
  static volatile MainActivity vivante;
  private static long panne = -120_000; private static int pannes;
  private static final String SITE = "https://appassets.androidplatform.net/web/index.html";
  private static final int AUTH = BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
  WebView w; private FrameLayout racine; private View voile; private Micro micro; private boolean pret, ouvert, demandeEnCours; private String aller = ""; private long parti; private int haut; private String quoi = ""; private byte[] aEcrire;
  private final ExecutorService disque = Executors.newSingleThreadExecutor(); private final java.util.concurrent.atomic.AtomicReference<String> attente = new java.util.concurrent.atomic.AtomicReference<>();
  private ActivityResultLauncher<String[]> droits; private ActivityResultLauncher<Intent> reglage, creer; private ActivityResultLauncher<String[]> choisir;

  @SuppressLint("SetJavaScriptEnabled") @Override protected void onCreate(Bundle b) {
    super.onCreate(null); WindowCompat.setDecorFitsSystemWindows(getWindow(), false); vivante = this; Rappels.canaux(this);
    WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);
    if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
    droits = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> { boolean ok = !r.isEmpty() && !r.containsValue(false); if (!ok && !r.isEmpty() && r.keySet().stream().noneMatch(this::shouldShowRequestPermissionRationale)) fiche(); perm(ok); });
    reglage = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> perm(true));
    creer = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> { boolean ok = false; Uri u = r.getData() == null ? null : r.getData().getData(); if (r.getResultCode() == RESULT_OK && u != null && aEcrire != null) try (OutputStream s = getContentResolver().openOutputStream(u, "wt")) { s.write(aEcrire); ok = true; } catch (Exception ignore) { } aEcrire = null; ev("saved", "{\"ok\":" + ok + "}"); });
    choisir = registerForActivityResult(new ActivityResultContracts.OpenDocument(), u -> { if (u == null) return; try (InputStream i = getContentResolver().openInputStream(u)) { ByteArrayOutputStream z = new ByteArrayOutputStream(); byte[] t = new byte[65536]; for (int n; (n = i.read(t)) > 0 && z.size() < 60_000_000; ) z.write(t, 0, n); byte[] d = z.toByteArray(); ev("file", new JSONObject().put("d", Base64.encodeToString(d, Base64.NO_WRAP)).toString()); } catch (Exception ignore) { } });
    micro = new Micro(this, (s, t) -> { try { ev("mic", new JSONObject().put("s", s).put("t", t).toString()); } catch (JSONException ignore) { } });
    racine = new FrameLayout(this); racine.setBackgroundResource(R.color.fond); w = new WebView(this); w.setBackgroundColor(Color.TRANSPARENT); racine.addView(w, new FrameLayout.LayoutParams(-1, -1)); setContentView(racine);
    ViewCompat.setOnApplyWindowInsetsListener(racine, (v, i) -> { Insets s = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()), k = i.getInsets(WindowInsetsCompat.Type.ime()); w.setPadding(0, 0, 0, 0); FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) w.getLayoutParams(); p.setMargins(s.left, 0, s.right, Math.max(s.bottom, k.bottom)); w.setLayoutParams(p); haut = s.top; marge(); return WindowInsetsCompat.CONSUMED; });
    WebSettings p = w.getSettings(); p.setJavaScriptEnabled(true); p.setAllowFileAccess(false); p.setAllowContentAccess(false); p.setTextZoom(100); p.setGeolocationEnabled(false); w.setOverScrollMode(View.OVER_SCROLL_NEVER); w.setLongClickable(true);
    WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG);
    WebViewAssetLoader.AssetsPathHandler tous = new WebViewAssetLoader.AssetsPathHandler(this);
    WebViewAssetLoader l = new WebViewAssetLoader.Builder().addPathHandler("/web/", x -> tous.handle("web/" + x)).build();
    w.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { WebResourceResponse a = l.shouldInterceptRequest(r.getUrl()); return a != null ? a : new WebResourceResponse("text/plain", "utf-8", 404, "Absent", Map.of(), new ByteArrayInputStream(new byte[0])); }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
      @Override public void onPageFinished(WebView v, String u) { pret = true; marge(); if (!verrou() || ouvert) reprise(aller); }
      @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { pret = false; long t = SystemClock.elapsedRealtime(); if (t - panne < 120_000 && ++pannes > 2) { TextView x = new TextView(MainActivity.this); x.setText("L'affichage s'est arrêté. Vos données sont en sécurité. Fermez Cap, mettez à jour « Android System WebView » et Chrome dans le Play Store, puis rouvrez Cap."); x.setPadding(60, 200, 60, 60); x.setTextSize(18); setContentView(x); } else { if (t - panne >= 120_000) pannes = 0; panne = t; recreate(); } return true; } });
    w.addJavascriptInterface(new Pont(), "CapN"); aller(getIntent()); w.loadUrl(SITE);
    getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) { @Override public void handleOnBackPressed() { if (!pret || voile != null) { moveTaskToBack(true); return; } w.evaluateJavascript("window.capBack?capBack():false", r -> { if (!"true".equals(r)) moveTaskToBack(true); }); } });
    if (verrou()) { fermer(); if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false); }
  }
  private void marge() { w.evaluateJavascript("document.documentElement.style.setProperty('--st','" + (haut / getResources().getDisplayMetrics().density) + "px')", null); }
  private void aller(Intent i) { String g = i == null ? null : i.getStringExtra("go"); aller = g == null ? "" : g; if (i != null) i.removeExtra("go"); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); aller(i); }
  @Override protected void onResume() { super.onResume(); vivante = this; if (verrou() && !ouvert) { if (!demandeEnCours) identifier(); } else if (pret) reprise(aller); }
  @Override protected void onPause() { super.onPause(); micro.arreter(false); vider(); }
  @Override protected void onStop() { super.onStop(); parti = SystemClock.elapsedRealtime(); vider(); }
  @Override protected void onStart() { super.onStart(); if (verrou() && ouvert && parti > 0 && SystemClock.elapsedRealtime() - parti > 60_000) fermer(); }
  @Override protected void onDestroy() { if (vivante == this) vivante = null; micro.arreter(false); vider(); disque.shutdown(); racine.removeView(w); w.destroy(); super.onDestroy(); }
  void reprise(String g) { if (!pret) return; aller = ""; try { ev("resume", new JSONObject().put("go", g).toString()); } catch (JSONException ignore) { } }
  void ev(String n, String o) { runOnUiThread(() -> { if (pret) w.evaluateJavascript("window.capEv&&capEv('" + n + "'," + o.replace("\u2028", "").replace("\u2029", "") + ")", null); }); }

  /* ---- Enregistrement ---- */
  private void ecrire() { String s = attente.getAndSet(null); if (s != null) try { Coffre.garder(getApplicationContext(), s); } catch (Exception e) { android.util.Log.e("Cap", "enregistrement", e); attente.compareAndSet(null, s); runOnUiThread(() -> Toast.makeText(this, "Enregistrement impossible. Vérifiez l'espace libre.", Toast.LENGTH_LONG).show()); } }
  private void vider() { try { disque.submit(this::ecrire).get(3, TimeUnit.SECONDS); } catch (Exception ignore) { } }

  /* ---- Verrou ---- */
  private boolean verrou() { return Rappels.pref(this).getBoolean("verrou", false); }
  private void fermer() {
    ouvert = false; if (voile != null) return; LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER); l.setBackgroundColor(0xFF3F52D0); l.setClickable(true);
    ImageView i = new ImageView(this); i.setImageResource(R.mipmap.ic_launcher); float d = getResources().getDisplayMetrics().density; l.addView(i, (int) (96 * d), (int) (96 * d));
    Button b = new Button(this); b.setText("Déverrouiller"); b.setAllCaps(false); b.setTextSize(17); b.setTextColor(0xFF2440C4); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Color.WHITE); g.setCornerRadius(18 * d); b.setBackground(g); b.setPadding((int) (30 * d), (int) (15 * d), (int) (30 * d), (int) (15 * d)); b.setOnClickListener(v -> identifier()); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, (int) (56 * d)); p.topMargin = (int) (28 * d); l.addView(b, p); voile = l; racine.addView(l, new FrameLayout.LayoutParams(-1, -1)); w.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  }
  private void demander(String titre, Runnable ok, Runnable non) {
    demandeEnCours = true;
    new BiometricPrompt(this, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
      @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { demandeEnCours = false; ok.run(); }
      @Override public void onAuthenticationError(int c, CharSequence m) { demandeEnCours = false; non.run(); } }).authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle(titre).setAllowedAuthenticators(AUTH).setConfirmationRequired(false).build());
  }
  private boolean possible() { KeyguardManager k = getSystemService(KeyguardManager.class); return k.isDeviceSecure(); }
  private void identifier() { if (!possible()) { ouvrir(); return; } demander("Ouvrir Cap", this::ouvrir, () -> { }); }
  private void ouvrir() { ouvert = true; if (voile != null) { racine.removeView(voile); voile = null; w.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO); } if (pret) reprise(aller); }

  /* ---- Autorisations ---- */
  private boolean a(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
  private void perm(boolean ok) { boolean r = switch (quoi) { case "mic" -> a(Manifest.permission.RECORD_AUDIO); case "cal" -> a(Manifest.permission.READ_CALENDAR) && a(Manifest.permission.WRITE_CALENDAR); default -> ok; }; ev("perm", "{\"k\":\"" + quoi + "\",\"ok\":" + r + "}"); }
  private void fiche() { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (ActivityNotFoundException ignore) { } }
  private void aller(String k) {
    quoi = k; Uri moi = Uri.parse("package:" + getPackageName()); NotificationManager n = getSystemService(NotificationManager.class);
    try { switch (k) {
      case "notif" -> { if (n.areNotificationsEnabled()) perm(true); else if (Build.VERSION.SDK_INT >= 33 && !a(Manifest.permission.POST_NOTIFICATIONS)) droits.launch(new String[]{Manifest.permission.POST_NOTIFICATIONS}); else reglage.launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); }
      case "exact" -> { if (Rappels.exact(this)) perm(true); else if (Build.VERSION.SDK_INT >= 31) reglage.launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, moi)); }
      case "batt" -> { if (getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) perm(true); else reglage.launch(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, moi)); }
      case "mic" -> { if (a(Manifest.permission.RECORD_AUDIO)) perm(true); else droits.launch(new String[]{Manifest.permission.RECORD_AUDIO}); }
      case "cal" -> { if (a(Manifest.permission.READ_CALENDAR) && a(Manifest.permission.WRITE_CALENDAR)) perm(true); else droits.launch(new String[]{Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR}); }
      default -> { } } } catch (ActivityNotFoundException e) { fiche(); }
  }

  /** Ce que la page peut demander au téléphone. */
  final class Pont {
    private final Context c = getApplicationContext();
    @JavascriptInterface public String load() { return Coffre.charger(c); }
    @JavascriptInterface public void save(String s) { attente.set(s); try { disque.execute(MainActivity.this::ecrire); } catch (RejectedExecutionException ignore) { } }
    @JavascriptInterface public String status() throws JSONException {
      SharedPreferences p = Rappels.pref(c); String i = p.getString("inst", null); if (i == null) p.edit().putString("inst", i = UUID.randomUUID().toString()).apply();
      return new JSONObject().put("notif", c.getSystemService(NotificationManager.class).areNotificationsEnabled() ? 1 : 0).put("exact", Rappels.exact(c) ? 1 : 0).put("batt", c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName()) ? 1 : 0).put("cal", a(Manifest.permission.READ_CALENDAR) && a(Manifest.permission.WRITE_CALENDAR) ? 1 : 0).put("mic", a(Manifest.permission.RECORD_AUDIO) ? 1 : 0).put("lock", verrou() ? 1 : 0).put("bio", possible() ? 1 : 0).put("inst", i).put("ver", BuildConfig.VERSION_NAME).toString();
    }
    @JavascriptInterface public void ask(String k) { runOnUiThread(() -> aller(k)); }
    @JavascriptInterface public void schedule(String s) { try { disque.execute(() -> { try { Rappels.remplacer(c, s); } catch (Exception e) { android.util.Log.e("Cap", "rappels", e); } }); } catch (RejectedExecutionException ignore) { } }
    @JavascriptInterface public String pend() { return Rappels.faits(c); }
    @JavascriptInterface public void test(String son) { new Handler(Looper.getMainLooper()).postDelayed(() -> { try { Rappels.montrer(c, new JSONObject().put("k", "test").put("t", "Les rappels fonctionnent").put("b", "Cap vous préviendra comme ceci.").put("at", System.currentTimeMillis()).put("go", "tab:home"), son); } catch (JSONException ignore) { } }, 10_000); }
    @JavascriptInterface public String calList() { try { return Agenda.liste(c); } catch (Exception e) { return "[]"; } }
    @JavascriptInterface public String calRead(double a, double b) { try { return Agenda.lire(c, (long) a, (long) b); } catch (Exception e) { return "[]"; } }
    @JavascriptInterface public String calPut(String s) { try { return "" + Agenda.poser(c, new JSONObject(s)); } catch (Exception e) { android.util.Log.w("Cap", "agenda", e); return "0"; } }
    @JavascriptInterface public String calGet(double i) { try { return Agenda.voir(c, (long) i); } catch (Exception e) { return "?"; } }
    @JavascriptInterface public void calDel(double i) { try { Agenda.retirer(c, (long) i); } catch (Exception ignore) { } }
    @JavascriptInterface public void calSync() { Agenda.actualiser(c); }
    @JavascriptInterface public void calOpen(double i) { runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, (long) i))); } catch (Exception ignore) { } }); }
    @JavascriptInterface public void mic(String m) { runOnUiThread(() -> { if (!a(Manifest.permission.RECORD_AUDIO)) ev("mic", "{\"s\":\"perm\"}"); else micro.ecouter(m); }); }
    @JavascriptInterface public void micStop(int g) { runOnUiThread(() -> micro.arreter(g == 1)); }
    @JavascriptInterface public void bar(String rgb) { runOnUiThread(() -> { String[] x = rgb.replaceAll("[^0-9,.]", "").split(","); if (x.length < 3) return; int r = (int) Float.parseFloat(x[0]), v = (int) Float.parseFloat(x[1]), b = (int) Float.parseFloat(x[2]); racine.setBackgroundColor(Color.rgb(r, v, b)); WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(r + v + b > 380); }); }
    @JavascriptInterface public void share(String n, String m, String d) { try { File f = new File(c.getCacheDir(), "partage"); f.mkdirs(); File[] old = f.listFiles(); if (old != null) for (File o : old) o.delete(); File g = new File(f, new File(n).getName()); try (OutputStream s = new FileOutputStream(g)) { s.write(Base64.decode(d, 0)); } Uri u = FileProvider.getUriForFile(c, "app.cap.perso.fichiers", g); Intent i = new Intent(Intent.ACTION_SEND).setType(m).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); i.setClipData(ClipData.newRawUri(n, u)); runOnUiThread(() -> startActivity(Intent.createChooser(i, n))); } catch (Exception e) { android.util.Log.w("Cap", "partage", e); } }
    @JavascriptInterface public void saveAs(String n, String m, String d) { runOnUiThread(() -> { aEcrire = Base64.decode(d, 0); try { creer.launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(m).putExtra(Intent.EXTRA_TITLE, n)); } catch (ActivityNotFoundException e) { ev("saved", "{\"ok\":false}"); } }); }
    @JavascriptInterface public void shareText(String t) { runOnUiThread(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Partager"))); }
    @JavascriptInterface public void pick() { runOnUiThread(() -> { try { choisir.launch(new String[]{"*/*"}); } catch (ActivityNotFoundException ignore) { } }); }
    @JavascriptInterface public void lock(int on) { runOnUiThread(() -> { if (!possible()) { ev("lock", "{\"msg\":\"Ajoutez d'abord un code ou une empreinte dans les réglages du téléphone\"}"); return; } demander(on == 1 ? "Verrouiller Cap" : "Retirer le verrou", () -> { Rappels.pref(c).edit().putBoolean("verrou", on == 1).commit(); ouvert = true; if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(on != 1); ev("lock", "{\"msg\":\"" + (on == 1 ? "Cap est verrouillé" : "Verrou retiré") + "\"}"); }, () -> ev("lock", "{}")); }); }
  }
}
