package app.cap.perso;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Fichiers chiffrés en AES-256-GCM, avec une clé gardée par la puce du téléphone. */
final class Coffre {
  private static final String CLE = "cap";
  private static SecretKey cle() throws Exception {
    KeyStore k = KeyStore.getInstance("AndroidKeyStore"); k.load(null);
    if (k.getKey(CLE, null) instanceof SecretKey s) return s;
    KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
    g.init(new KeyGenParameterSpec.Builder(CLE, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
    return g.generateKey();
  }
  static synchronized void ecrire(Context c, String nom, String txt) throws Exception {
    Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.ENCRYPT_MODE, cle());
    byte[] d = x.doFinal(txt.getBytes(StandardCharsets.UTF_8)), iv = x.getIV();
    AtomicFile f = new AtomicFile(new File(c.getFilesDir(), nom)); FileOutputStream o = f.startWrite();
    try { o.write(iv.length); o.write(iv); o.write(d); f.finishWrite(o); } catch (IOException e) { f.failWrite(o); throw e; }
  }
  private static String dechiffrer(byte[] b) throws Exception {
    int n = b[0]; Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.DECRYPT_MODE, cle(), new GCMParameterSpec(128, b, 1, n));
    return new String(x.doFinal(b, 1 + n, b.length - 1 - n), StandardCharsets.UTF_8);
  }
  static synchronized String lire(Context c, String nom) throws Exception {
    File f = new File(c.getFilesDir(), nom);
    if (!f.exists() && !new File(f.getPath() + ".bak").exists() && !new File(f.getPath() + ".new").exists()) return "";
    return dechiffrer(new AtomicFile(f).readFully());
  }
  /** Données de l'app, avec une copie interne par jour sur 7 jours. "!" : illisible. */
  static String charger(Context c) {
    try { return lire(c, "cap.dat"); } catch (Exception e) {
      File[] L = c.getFilesDir().listFiles((d, n) -> n.startsWith("jour-"));
      if (L != null) { Arrays.sort(L, Comparator.comparing(File::getName).reversed()); for (File f : L) try { return lire(c, f.getName()); } catch (Exception ignore) { } }
      return "!";
    }
  }
  static void garder(Context c, String txt) throws Exception {
    ecrire(c, "cap.dat", txt);
    String j = "jour-" + new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    if (!new File(c.getFilesDir(), j).exists()) {
      ecrire(c, j, txt); File[] L = c.getFilesDir().listFiles((d, n) -> n.startsWith("jour-"));
      if (L != null && L.length > 7) { Arrays.sort(L, Comparator.comparing(File::getName)); for (int i = 0; i < L.length - 7; i++) L[i].delete(); }
    }
  }
}
