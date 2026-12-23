package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;

/** File-picker backup flow; selection and active work survive Activity recreation. */
final class BackupActions implements BackupOperationObserver {
    private static final int EXPORT = 101, IMPORT = 102;
    private final Activity activity;
    private final Operation operation;
    private android.view.View exportButton, importButton;
    private int sections = ConversationBackup.APP_SETTINGS | ConversationBackup.CONVERSATION_SETTINGS;
    private boolean pending;
    private AlertDialog selectionDialog;
    BackupActions(Activity activity, Bundle state, Operation operation) {
        this.activity = activity;
        this.operation = operation;
        if (state != null) {
            sections = state.getInt("backup_sections", sections);
            pending = state.getBoolean("backup_pending");
        }
    }
    Operation operation() { return operation; }
    void detach() { operation.detach(this); }
    void save(Bundle out) { out.putInt("backup_sections", sections); out.putBoolean("backup_pending", pending); }
    /** Adds Export and Import as two side-by-side action tiles. */
    void addTo(LinearLayout parent) {
        LinearLayout row = Ui.horizontal(activity);
        row.setGravity(android.view.Gravity.TOP);
        exportButton = tile(R.id.export_backup_tile, R.drawable.ic_export, R.string.export_backup, R.string.export_backup_detail, () -> choose(true));
        importButton = tile(R.id.import_backup_tile, R.drawable.ic_import, R.string.import_backup, R.string.import_backup_detail, () -> choose(false));
        row.addView(exportButton, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams importLayout = new LinearLayout.LayoutParams(0, -1, 1);
        importLayout.setMarginStart(dp(12));
        row.addView(importButton, importLayout);
        LinearLayout.LayoutParams rowLayout = Ui.fill(); rowLayout.bottomMargin = dp(20);
        parent.addView(row, rowLayout);
        operation.attach(this);
        updateButtons();
    }
    private android.view.View tile(int id, int icon, int title, int detail, Runnable action) {
        LinearLayout tile = Ui.vertical(activity);
        tile.setId(id);
        tile.setPadding(dp(16), dp(16), dp(16), dp(18));
        Ui.surface(tile, Ui.color(activity, R.color.surface), 24);
        tile.addView(Ui.badge(activity, icon, Ui.color(activity, R.color.accent), Ui.color(activity, R.color.accent_surface), 44));
        android.widget.TextView name = Ui.text(activity, activity.getText(title), Ui.Type.HEADLINE, Ui.color(activity, R.color.ink));
        name.setPadding(0, dp(14), 0, 0);
        tile.addView(name, Ui.fill());
        android.widget.TextView text = Ui.text(activity, activity.getText(detail), Ui.Type.BODY_SMALL, Ui.color(activity, R.color.muted));
        text.setPadding(0, dp(4), 0, 0);
        tile.addView(text, Ui.fill());
        tile.setFocusable(true);
        tile.setContentDescription(activity.getText(title));
        Ui.announceAs(tile, Button.class);
        tile.setOnClickListener(view -> action.run());
        return tile;
    }
    private void updateButtons() {
        boolean enabled = !pending && !operation.working();
        for (android.view.View tile : new android.view.View[] {exportButton, importButton}) if (tile != null) {
            tile.setEnabled(enabled); tile.setAlpha(enabled ? 1f : .5f);
        }
    }
    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
    private void choose(boolean exporting) {
        LinearLayout panel = Ui.vertical(activity);
        // The styled sheet supplies the side padding.
        panel.setPadding(0, dp(2), 0, dp(4));
        int[] labels = {R.string.backup_all, R.string.backup_app_settings, R.string.backup_conversation_settings};
        int[] values = {ConversationBackup.APP_SETTINGS | ConversationBackup.CONVERSATION_SETTINGS,
            ConversationBackup.APP_SETTINGS, ConversationBackup.CONVERSATION_SETTINGS};
        int[] chosen = {values[0]};
        LinearLayout choices = Ui.vertical(activity);
        choices.setId(R.id.backup_sections);
        for (int i = 0; i < labels.length; i++) {
            int value = values[i];
            Ui.ChoiceRow option = new Ui.ChoiceRow(activity, activity.getText(labels[i]), null, 0);
            option.setChecked(i == 0);
            option.setOnClickListener(view -> {
                chosen[0] = value;
                for (int j = 0; j < choices.getChildCount(); j++) ((android.widget.Checkable) choices.getChildAt(j)).setChecked(choices.getChildAt(j) == view);
            });
            LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(2);
            choices.addView(option, layout);
        }
        LinearLayout.LayoutParams choicesLayout = Ui.fill();
        choicesLayout.setMarginStart(-dp(8)); choicesLayout.setMarginEnd(-dp(8));
        panel.addView(choices, choicesLayout);
        LinearLayout extras = Ui.group(activity);
        extras.setBackground(Ui.rounded(activity, Ui.color(activity, R.color.neutral_surface), 20));
        Switch previews = Rows.toggle(extras, R.id.backup_include_previews, R.drawable.ic_chat,
            activity.getText(R.string.backup_include_previews), null, false, on -> { });
        LinearLayout.LayoutParams extrasLayout = Ui.fill(); extrasLayout.topMargin = dp(10);
        panel.addView(extras, extrasLayout);
        selectionDialog = StyledDialogs.confirm(activity, exporting ? R.drawable.ic_export : R.drawable.ic_import,
            exporting ? R.string.export_backup : R.string.import_backup, null, panel,
            R.string.cancel, R.string.continue_action, false, () -> {
                sections = chosen[0];
                if (previews.isChecked()) sections |= ConversationBackup.MESSAGES;
                if (exporting) StyledDialogs.confirm(activity, R.drawable.ic_export, R.string.export_backup,
                    summary(sections) + "\n\n" + activity.getString(R.string.export_backup_notice), null,
                    R.string.cancel, R.string.continue_action, false, () -> openFile(true), null);
                else openFile(false);
            }, null);
    }
    private String summary(int selected) {
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        if ((selected & ConversationBackup.APP_SETTINGS) != 0) labels.add(activity.getString(R.string.backup_app_settings));
        if ((selected & ConversationBackup.CONVERSATION_SETTINGS) != 0) labels.add(activity.getString(R.string.backup_conversation_settings));
        if ((selected & ConversationBackup.MESSAGES) != 0) labels.add(activity.getString(R.string.backup_message_previews));
        return activity.getString(R.string.backup_selected, android.text.TextUtils.join(", ", labels));
    }
    /** Sticker images uses the network, so an import that turns it on explains that first, as the switch does. */
    private boolean turnsOnStickerImages(ConversationBackup.Data imported) {
        return (imported.sections & ConversationBackup.APP_SETTINGS) != 0 && imported.hasCallStickerSortScreenshot
            && imported.stickerImages && !StickerImages.enabled(activity);
    }
    private void openFile(boolean exporting) {
        Intent intent = new Intent(exporting ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(exporting ? "application/octet-stream" : "*/*");
        if (exporting) intent.putExtra(Intent.EXTRA_TITLE, "line-notification-enhancer-backup.lne");
        pending = true; updateButtons();
        try { activity.startActivityForResult(intent, exporting ? EXPORT : IMPORT); }
        catch (ActivityNotFoundException unavailable) { pending = false; updateButtons(); error(); }
    }
    private void error() {
        StyledDialogs.info(activity, R.drawable.ic_warning, R.string.backup_error_title, R.string.backup_error_message);
    }
    void result(int request, int result, Intent intent) {
        if (request != EXPORT && request != IMPORT) return;
        pending = false; updateButtons();
        if (result != Activity.RESULT_OK || intent == null || intent.getData() == null) return;
        android.net.Uri uri = intent.getData();
        final int selected = sections;
        ConversationBackup.Data snapshot = request == EXPORT ? BackupStorage.snapshot(activity, selected) : null;
        operation.start(activity.getApplicationContext(), uri, selected, snapshot);
        updateButtons();
        Toast.makeText(activity, R.string.backup_working, Toast.LENGTH_SHORT).show();
    }
    @Override public void changed() {
        updateButtons();
        int outcome = operation.outcome();
        if (outcome == Operation.EXPORTED) {
            operation.consume();
            Toast.makeText(activity, R.string.export_backup_done, Toast.LENGTH_LONG).show();
        } else if (outcome == Operation.ERROR) {
            operation.consume(); error();
        } else if (outcome == Operation.IMPORTED) {
            ConversationBackup.Data imported = operation.imported();
            if (imported.sections == 0) {
                operation.consume();
                StyledDialogs.info(activity, R.drawable.ic_import, R.string.import_backup, R.string.backup_missing_sections);
                return;
            }
            // Closing without importing, by Cancel, Back, or a tap outside, discards the read backup.
            StyledDialogs.confirm(activity, R.drawable.ic_import, R.string.import_backup,
                summary(imported.sections) + "\n\n" + activity.getResources().getQuantityString(
                    R.plurals.import_backup_notice, imported.entries.size(), imported.entries.size())
                    + (turnsOnStickerImages(imported) ? "\n\n" + activity.getString(R.string.import_sticker_images)
                        + "\n\n" + activity.getString(R.string.sticker_images_details) : ""), null,
                R.string.cancel, R.string.import_backup, false, () -> {
                    operation.consume(); BackupStorage.merge(activity, imported);
                    // An imported icon choice takes effect right away, like a choice on the App icon page.
                    if ((imported.sections & ConversationBackup.APP_SETTINGS) != 0) AppIconSettings.apply(activity);
                    Toast.makeText(activity, R.string.import_backup_done, Toast.LENGTH_LONG).show(); activity.recreate();
                }, operation::consume);
        }
    }

    static final class Operation {
        static final int NONE = 0, EXPORTED = 1, IMPORTED = 2, ERROR = 3;
        private final Handler main = new Handler(Looper.getMainLooper());
        private boolean working;
        private int outcome;
        private ConversationBackup.Data imported;
        private BackupOperationObserver observer;
        synchronized boolean working() { return working; }
        synchronized int outcome() { return outcome; }
        synchronized ConversationBackup.Data imported() { return imported; }
        void attach(BackupOperationObserver value) {
            synchronized (this) { observer = value; }
            value.changed();
        }
        synchronized void detach(BackupOperationObserver value) { if (observer == value) observer = null; }
        synchronized void consume() { outcome = NONE; imported = null; }
        void start(Context context, android.net.Uri uri, int selected, ConversationBackup.Data snapshot) {
            synchronized (this) { working = true; outcome = NONE; imported = null; }
            new Thread(() -> {
                try {
                    if (snapshot != null) {
                        byte[] bytes = ConversationBackup.encode(snapshot);
                        try (java.io.OutputStream output = context.getContentResolver().openOutputStream(uri, "wt")) {
                            if (output == null) throw new java.io.IOException("No output stream");
                            output.write(bytes);
                        }
                        complete(EXPORTED, null);
                    } else {
                        byte[] bytes;
                        try (java.io.InputStream input = context.getContentResolver().openInputStream(uri);
                                java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
                            if (input == null) throw new java.io.IOException("No input stream");
                            byte[] chunk = new byte[8192]; int count;
                            while ((count = input.read(chunk)) != -1) {
                                if (output.size() + count > ConversationBackup.MAX_BYTES) throw new java.io.IOException("Backup too large");
                                output.write(chunk, 0, count);
                            }
                            bytes = output.toByteArray();
                        }
                        complete(IMPORTED, ConversationBackup.select(ConversationBackup.decode(bytes), selected));
                    }
                } catch (Exception failure) { complete(ERROR, null); }
            }, "conversation-backup").start();
        }
        private void complete(int result, ConversationBackup.Data data) {
            synchronized (this) { working = false; outcome = result; imported = data; }
            notifyObserver();
        }
        private void notifyObserver() {
            BackupOperationObserver target;
            synchronized (this) { target = observer; }
            if (target != null) main.post(() -> {
                synchronized (Operation.this) { if (observer != target) return; }
                target.changed();
            });
        }
    }
}

interface BackupOperationObserver { void changed(); }
