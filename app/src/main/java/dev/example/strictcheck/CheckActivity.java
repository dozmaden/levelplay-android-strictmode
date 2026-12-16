package dev.example.strictcheck;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.StrictMode;
import android.util.Log;
import android.widget.EditText;
import android.widget.TextView;

import com.unity3d.mediation.LevelPlay;
import com.unity3d.mediation.LevelPlayConfiguration;
import com.unity3d.mediation.LevelPlayInitError;
import com.unity3d.mediation.LevelPlayInitListener;
import com.unity3d.mediation.LevelPlayInitRequest;
import com.unity3d.mediation.LevelPlayPrivacySettings;

import java.lang.ref.WeakReference;

public final class CheckActivity extends Activity {
    private static final String TAG = "InitProbe";
    // Keep the result across rotation without handing the SDK an Activity.
    private static WeakReference<CheckActivity> visible = new WeakReference<>(null);
    private static int status = R.string.idle;
    private static int errorCode;

    private static final LevelPlayInitListener CALLBACK = new LevelPlayInitListener() {
        @Override public void onInitSuccess(LevelPlayConfiguration configuration) {
            report(R.string.success, 0);
        }

        @Override public void onInitFailed(LevelPlayInitError error) {
            report(R.string.failure, error.getErrorCode());
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.check);
        findViewById(R.id.initialize).setOnClickListener(v -> initialize());

        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                .detectDiskReads().penaltyLog().build());
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                .detectIncorrectContextUse().detectUntaggedSockets().penaltyLog().build());
        Log.i(TAG, "Policies enabled");
    }

    @Override protected void onResume() {
        super.onResume();
        visible = new WeakReference<>(this);
        render();
    }

    @Override protected void onPause() {
        visible.clear();
        super.onPause();
    }

    private void initialize() {
        if (status != R.string.idle) return;
        EditText input = findViewById(R.id.key);
        String key = input.getText().toString().trim();
        if (!key.matches("[a-zA-Z0-9]{5,10}")) {
            input.setError(getString(R.string.invalid));
            return;
        }
        input.getText().clear();
        status = R.string.pending;
        render();
        Log.i(TAG, "Starting initialization");
        LevelPlayPrivacySettings.setGDPRConsent(false);
        LevelPlayPrivacySettings.setCCPA(true);
        LevelPlay.setMetaData("is_test_suite", "enable");
        LevelPlayInitRequest request = new LevelPlayInitRequest.Builder(key).build();
        LevelPlay.init(getApplicationContext(), request, CALLBACK);
    }

    private static void report(int result, int code) {
        new Handler(Looper.getMainLooper()).post(() -> {
            status = result;
            errorCode = code;
            Log.i(TAG, result == R.string.success ? "Initialized" : "Failed with code " + code);
            CheckActivity current = visible.get();
            if (current != null) current.render();
        });
    }

    private void render() {
        findViewById(R.id.initialize).setEnabled(status == R.string.idle);
        findViewById(R.id.key).setEnabled(status == R.string.idle);
        TextView message = findViewById(R.id.status);
        message.setText(status == R.string.failure ? getString(R.string.failure, errorCode) : getString(status));
    }
}
