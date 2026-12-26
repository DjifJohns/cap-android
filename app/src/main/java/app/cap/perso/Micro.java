package app.cap.perso;
import android.content.*;
import android.os.*;
import android.speech.*;
import org.json.JSONObject;
import org.vosk.*;
import org.vosk.android.SpeechService;
import java.io.*;
import java.util.*;

/** Écoute en français : moteur du téléphone hors ligne, puis moteur du téléphone, puis Vosk embarqué. Un moteur qui ne répond pas est abandonné, puis évité pendant un jour. */
class Micro {
  interface Sortie { void dire(String s, String t); }
  private final Context c; private final Sortie o; private final Handler h = new Handler(Looper.getMainLooper());
  private SpeechRecognizer r; private SpeechService v; private Model modele; private int tour; private String texte = ""; private boolean fini = true;
  static final long REPONSE = 2500, SILENCE = 15000, PAUSE = 6000, JOUR = 86400000L;
  private Runnable garde;
  /** Une seule surveillance à la fois : sans nouvelles du moteur, on agit. */
  private void veiller(int n, long ms, Runnable quoi) { if (garde != null) h.removeCallbacks(garde); garde = quoi == null ? null : () -> { if (n == tour && !fini) quoi.run(); }; if (garde != null) h.postDelayed(garde, ms); }
  private boolean muet(String m) { long d = System.currentTimeMillis() - Rappels.pref(c).getLong("muet-" + m, 0); return d >= 0 && d < JOUR; }
  private void noter(String m) { Rappels.pref(c).edit().putLong("muet-" + m, System.currentTimeMillis()).apply(); }
  Micro(Context c, Sortie o) { this.c = c; this.o = o; }
  private static Intent demande() { return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR").putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fr-FR").putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L).putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L); }
  void ecouter(String mode) {
    lacher(); fini = false; texte = ""; int n = ++tour;
    if ("off".equals(mode)) { vosk(n); return; }
    if (Build.VERSION.SDK_INT >= 33 && !muet("local") && SpeechRecognizer.isOnDeviceRecognitionAvailable(c)) {
      SpeechRecognizer s; try { s = SpeechRecognizer.createOnDeviceSpeechRecognizer(c); } catch (Exception e) { telephone(n); return; }
      r = s; boolean[] vu = {false}; Runnable sinon = () -> { if (!vu[0] && n == tour) { vu[0] = true; telephone(n); } }; h.postDelayed(sinon, 1200);
      s.checkRecognitionSupport(demande(), c.getMainExecutor(), new RecognitionSupportCallback() {
        @Override public void onSupportResult(RecognitionSupport p) { if (vu[0] || n != tour) return; vu[0] = true; h.removeCallbacks(sinon); if (p.getInstalledOnDeviceLanguages().stream().anyMatch(l -> l.startsWith("fr"))) lancer(s, n, "local", () -> telephone(n)); else telephone(n); }
        @Override public void onError(int e) { h.removeCallbacks(sinon); sinon.run(); } });
    } else telephone(n);
  }
  boolean reseau() { android.net.ConnectivityManager m = c.getSystemService(android.net.ConnectivityManager.class); android.net.NetworkCapabilities k = m.getNetworkCapabilities(m.getActiveNetwork()); return k != null && k.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED); }
  private void telephone(int n) { if (n != tour) return; if (muet("tel") || !reseau() || !SpeechRecognizer.isRecognitionAvailable(c)) { vosk(n); return; } try { if (r != null) r.destroy(); r = SpeechRecognizer.createSpeechRecognizer(c); lancer(r, n, "tel", () -> { o.dire("again", ""); vosk(n); }); } catch (Exception e) { vosk(n); } }
  private void lancer(SpeechRecognizer s, int n, String nom, Runnable suite) {
    boolean[] mort = {false}; Runnable sinon = () -> { if (mort[0]) return; mort[0] = true; veiller(n, 0, null); suite.run(); };
    s.setRecognitionListener(new android.speech.RecognitionListener() {
      private String un(Bundle b) { List<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); return l == null || l.isEmpty() ? "" : l.get(0); }
      @Override public void onPartialResults(Bundle b) { String t = un(b); if (n == tour && !fini && !mort[0] && !t.isEmpty()) { veiller(n, PAUSE, () -> arreter(true)); texte = t; o.dire("part", t); } }
      @Override public void onResults(Bundle b) { if (n != tour || fini || mort[0]) return; String t = un(b); fin(t.isEmpty() ? texte : t); }
      @Override public void onError(int e) { if (n != tour || fini || mort[0]) return; if (!texte.isEmpty()) fin(texte); else if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) fin(""); else sinon.run(); }
      @Override public void onReadyForSpeech(Bundle b) { if (n == tour && !fini && !mort[0]) { veiller(n, SILENCE, () -> arreter(true)); o.dire("ready", ""); } } @Override public void onBeginningOfSpeech() { } @Override public void onRmsChanged(float f) { } @Override public void onBufferReceived(byte[] b) { } @Override public void onEndOfSpeech() { } @Override public void onEvent(int i, Bundle b) { }
    }); veiller(n, REPONSE, () -> { noter(nom); sinon.run(); }); s.startListening(demande());
  }
  private void fin(String t) { if (fini) return; fini = true; lacher(); o.dire(t.isEmpty() ? "none" : "final", t); }
  private static void copier(android.content.res.AssetManager a, String de, File vers) throws IOException { String[] l = a.list(de); if (l != null && l.length > 0) { vers.mkdirs(); for (String s : l) copier(a, de + "/" + s, new File(vers, s)); } else try (InputStream i = a.open(de); OutputStream s = new FileOutputStream(vers)) { byte[] t = new byte[65536]; for (int n; (n = i.read(t)) > 0; ) s.write(t, 0, n); } }
  static File preparer(Context c) throws IOException { File d = new File(c.getNoBackupFilesDir(), "voix-fr"), ok = new File(d, "pret-" + BuildConfig.VERSION_CODE); if (!ok.exists()) { copier(c.getAssets(), "voix-fr", d); ok.createNewFile(); } return d; }
  private synchronized void charger() throws IOException { if (modele == null) modele = new Model(preparer(c).getPath()); }
  private void vosk(int n) {
    if (n != tour) return; veiller(n, 0, null); if (r != null) { try { r.destroy(); } catch (Exception ignore) { } r = null; }
    new Thread(() -> { try { charger(); h.post(() -> demarrer(n)); } catch (Throwable e) { android.util.Log.w("Cap", "vosk", e); h.post(() -> { if (n == tour) { fini = true; o.dire("err", ""); } }); } }).start();
  }
  private void demarrer(int n) {
    if (n != tour) return;
    try {
      v = new SpeechService(new Recognizer(modele, 16000f), 16000f); o.dire("ready", ""); Runnable assez = () -> { if (n == tour) fin(texte); }; h.postDelayed(assez, 9000);
      v.startListening(new org.vosk.android.RecognitionListener() {
        private String lu(String j, String k) { try { return new JSONObject(j).optString(k).trim(); } catch (Exception e) { return ""; } }
        private void suite(String j) { String t = lu(j, "text"); if (n != tour || fini || t.isEmpty()) return; texte = (texte + " " + t).trim(); o.dire("part", texte); h.removeCallbacks(assez); h.postDelayed(assez, 1300); }
        @Override public void onPartialResult(String j) { String t = lu(j, "partial"); if (n != tour || fini || t.isEmpty()) return; h.removeCallbacks(assez); h.postDelayed(assez, 9000); o.dire("part", (texte + " " + t).trim()); }
        @Override public void onResult(String j) { suite(j); }
        @Override public void onFinalResult(String j) { String t = lu(j, "text"); if (n != tour || fini) return; fin((texte + " " + t).trim()); }
        @Override public void onError(Exception e) { if (n == tour && !fini) { fini = true; o.dire("err", ""); } }
        @Override public void onTimeout() { if (n == tour) fin(texte); } });
    } catch (Exception e) { fini = true; o.dire("err", ""); }
  }
  /** garder : terminer et rendre le texte ; sinon tout abandonner. */
  void arreter(boolean garder) {
    if (!garder) { fini = true; tour++; lacher(); return; } if (fini) return; int n = tour;
    if (v != null) v.stop(); else if (r != null) r.stopListening(); h.postDelayed(() -> { if (n == tour && !fini) fin(texte); }, 2500);
  }
  /** Cap passe derrière une autre fenêtre : on arrête et on le dit à la page. */
  void pause() { boolean e = !fini; arreter(false); if (e) o.dire("none", ""); }
  private void lacher() { veiller(0, 0, null); if (r != null) { try { r.destroy(); } catch (Exception ignore) { } r = null; } if (v != null) { SpeechService x = v; v = null; try { x.cancel(); x.shutdown(); } catch (Exception ignore) { } } }
}
