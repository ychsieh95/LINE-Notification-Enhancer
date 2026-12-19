package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Backup & data: export and import, then the actions that erase data for every conversation. */
public final class BackupActivity extends InformationActivity {
    private BackupActions backups;

    @Override public void onCreate(android.os.Bundle state) {
        BackupActions.Operation operation = (BackupActions.Operation) getLastNonConfigurationInstance();
        backups = new BackupActions(this, state, operation == null ? new BackupActions.Operation() : operation);
        super.onCreate(state);
    }
    @Override public Object onRetainNonConfigurationInstance() { return backups.operation(); }
    @Override protected void onDestroy() { backups.detach(); super.onDestroy(); }
    @Override public void onSaveInstanceState(android.os.Bundle out) {
        super.onSaveInstanceState(out); backups.save(out);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data); backups.result(request, result, data);
    }
    @Override protected int titleResource() { return R.string.category_backup_data; }
    @Override protected int introductionResource() { return R.string.backup_intro; }
    @Override protected void addSections(LinearLayout parent) {
        backups.addTo(parent);
        // Actions that erase data for every conversation come last, as red rows that say what changes.
        LinearLayout data = group(parent, R.string.manage_data);
        note(data, R.string.manage_data_notice);
        destructiveRow(data, R.id.reset_controls_row, R.drawable.ic_reset, R.string.reset_controls, R.string.reset_controls_detail, () ->
            StyledDialogs.confirm(this, R.drawable.ic_reset, R.string.reset_controls_confirm_title,
                R.string.reset_controls_confirm_message, R.string.reset, true, () -> {
                    MainActivity.resetChatControls(this, LineNotificationService.instance);
                    Toast.makeText(this, R.string.controls_reset, Toast.LENGTH_SHORT).show();
                }));
        destructiveRow(data, R.id.clear_all_previews_row, R.drawable.ic_clear_all, R.string.clear_all_previews, R.string.clear_all_previews_detail, () ->
            StyledDialogs.confirm(this, R.drawable.ic_clear_all, R.string.clear_confirm_title,
                R.string.clear_confirm_message, R.string.clear, true, () -> MainActivity.clearPreviews(this)));
    }
}
