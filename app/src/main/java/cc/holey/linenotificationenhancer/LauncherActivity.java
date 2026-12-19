package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Launcher aliases finish here; the visible task uses the stable MainActivity component. */
public final class LauncherActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        // A debug demo session may still be active in this process; replace its screens with real data.
        boolean leavingDemo = ScreenshotDemo.active();
        ScreenshotDemo.deactivate();
        startActivity(new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | (leavingDemo ? Intent.FLAG_ACTIVITY_CLEAR_TASK
                : Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)));
        finish();
    }
}
