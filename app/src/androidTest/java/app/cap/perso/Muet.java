package app.cap.perso;
import android.content.Intent;
import android.speech.RecognitionService;

/** Service vocal de test qui ne répond jamais. */
public class Muet extends RecognitionService {
  @Override protected void onStartListening(Intent i, Callback c) { android.util.Log.i("CapT", "muet appelé"); }
  @Override protected void onCancel(Callback c) { }
  @Override protected void onStopListening(Callback c) { }
}
