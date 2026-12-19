package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Report or suggest: a form that sends a message to the developer through holey.cc, and other ways to get in
 * touch. The form goes online only when Send is tapped.
 */
public final class ContactActivity extends InformationActivity {
    private EditText name, email, subject, message;
    private Switch includeVersions, includeDevice;
    private Button send;
    private FrameLayout status;
    private boolean sending;

    @Override protected int titleResource() { return R.string.report_or_suggest; }
    @Override protected int introductionResource() { return R.string.report_or_suggest_intro; }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout form = group(parent, R.string.contact_send_title);
        form.setPadding(dp(16), dp(16), dp(16), dp(16));
        name = field(form, R.id.contact_name_field, R.string.contact_name, ContactSender.NAME_MAX,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS, null);
        email = field(form, R.id.contact_email_field, R.string.contact_email_label, ContactSender.EMAIL_MAX,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, null);
        subject = field(form, R.id.contact_subject_field, R.string.contact_subject, ContactSender.SUBJECT_MAX,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, null);
        message = field(form, R.id.contact_message_field, R.string.contact_message, ContactSender.MESSAGE_MAX,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            getText(R.string.contact_message_help));
        name.setAutofillHints(View.AUTOFILL_HINT_NAME);
        email.setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS);

        includeVersions = option(form, R.id.contact_include_versions, R.string.contact_include_versions, appVersion(), true);
        // Off by default: device details are sent only when the person chooses to include them.
        includeDevice = option(form, R.id.contact_include_device, R.string.contact_include_device, deviceSummary(), false);

        TextView note = Ui.text(this, getText(R.string.contact_note), Ui.Type.BODY_SMALL, MUTED);
        form.addView(note, Ui.margins(Ui.fill(), this, 0, 4, 0, 12));

        status = new FrameLayout(this);
        status.setId(R.id.contact_status);
        status.setVisibility(View.GONE);
        form.addView(status, Ui.margins(Ui.fill(), this, 0, 0, 0, 12));

        send = Ui.button(this, getText(R.string.contact_send), R.drawable.ic_email, Ui.Kind.FILLED, this::submit);
        send.setId(R.id.contact_send_button);
        form.addView(send, Ui.fill());

        LinearLayout ways = group(parent, R.string.contact_other_ways);
        Rows.external(ways, R.id.contact_form_row, R.drawable.ic_open_external, getText(R.string.open_contact_form),
            Uri.parse(getString(R.string.contact_form_url)).getHost(), () -> openLink(getString(R.string.contact_form_url)));
        Rows.external(ways, R.id.send_email_row, R.drawable.ic_email, getText(R.string.send_email), getString(R.string.contact_email),
            () -> composeEmail(getString(R.string.contact_email)));
        setSending(sending);
    }

    /** A switch row with a title and the value it would send. */
    private Switch option(LinearLayout form, int id, int title, CharSequence detail, boolean checked) {
        LinearLayout row = Ui.horizontal(this);
        row.setMinimumHeight(dp(56));
        LinearLayout labels = Ui.vertical(this);
        labels.addView(Ui.text(this, getText(title), Ui.Type.BODY, INK), Ui.fill());
        labels.addView(Ui.text(this, detail, Ui.Type.BODY_SMALL, MUTED), Ui.fill());
        row.addView(labels, Ui.weight(1));
        Switch toggle = Ui.toggle(this);
        toggle.setId(id);
        toggle.setContentDescription(getText(title));
        toggle.setChecked(checked);
        row.addView(toggle);
        row.setOnClickListener(view -> toggle.toggle());
        form.addView(row, Ui.margins(Ui.fill(), this, 0, 4, 0, 4));
        return toggle;
    }

    /** A labeled text field that keeps at most {@code max} characters, with optional help text below it. */
    private EditText field(LinearLayout form, int id, int label, int max, int inputType, CharSequence help) {
        TextView heading = Ui.text(this, getText(label), Ui.Type.LABEL, MUTED);
        heading.setLabelFor(id);
        form.addView(heading, Ui.margins(Ui.fill(), this, 4, 0, 4, 6));
        EditText field = new EditText(this);
        field.setId(id);
        Ui.style(field, Ui.Type.BODY, INK);
        field.setBackground(Ui.outlined(this, Ui.color(this, R.color.neutral_surface), Ui.color(this, R.color.divider), 1, 16));
        field.setPadding(dp(16), dp(12), dp(16), dp(12));
        field.setInputType(inputType);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
        boolean multiLine = (inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        if (multiLine) {
            field.setMinLines(5); field.setMaxLines(12);
            field.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        } else {
            field.setSingleLine(true);
            field.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        }
        form.addView(field, Ui.margins(Ui.fill(), this, 0, 0, 0, help == null ? 14 : 6));
        if (help != null) form.addView(Ui.text(this, help, Ui.Type.CAPTION, MUTED), Ui.margins(Ui.fill(), this, 4, 0, 4, 10));
        return field;
    }

    private void submit() {
        if (sending) return;
        EditText firstInvalid = null;
        firstInvalid = check(email, R.string.contact_email_label, ContactSender.EMAIL_MAX, firstInvalid);
        if (email.getError() == null && !Patterns.EMAIL_ADDRESS.matcher(text(email)).matches()) {
            email.setError(getString(R.string.contact_invalid_email));
            if (firstInvalid == null) firstInvalid = email;
        }
        firstInvalid = check(subject, R.string.contact_subject, ContactSender.SUBJECT_MAX, firstInvalid);
        firstInvalid = check(message, R.string.contact_message, ContactSender.MESSAGE_MAX, firstInvalid);
        if (firstInvalid != null) { scrollTo(firstInvalid, firstInvalid); return; }

        hideKeyboard();
        boolean versions = includeVersions.isChecked(), device = includeDevice.isChecked();
        ContactSender.Message outgoing = new ContactSender.Message(text(name).isEmpty() ? null : text(name), text(email), text(subject), text(message),
            versions ? versionName() : null, device ? ContactSender.Device.current() : null, chinese() ? "zh-tw" : "en-us");
        setSending(true);
        showStatus(null);
        ContactSender.send(this, outgoing, result -> {
            if (isFinishing() || isDestroyed()) return;
            setSending(false);
            showStatus(result);
            if (result == ContactSender.Result.SENT) { subject.setText(""); message.setText(""); }
        });
    }

    private EditText check(EditText field, int label, int max, EditText firstInvalid) {
        String value = text(field);
        String error = value.isEmpty() ? getString(R.string.contact_required, getString(label))
            : value.length() > max ? getString(R.string.contact_too_long, getString(label), java.text.NumberFormat.getInstance().format(max))
            : null;
        field.setError(error);
        return firstInvalid == null && error != null ? field : firstInvalid;
    }

    private void setSending(boolean on) {
        sending = on;
        if (send == null) return;
        send.setEnabled(!on);
        Ui.setLabel(send, getText(on ? R.string.contact_sending : R.string.contact_send));
        for (View view : new View[] {name, email, subject, message, includeVersions, includeDevice}) view.setEnabled(!on);
    }

    /** Shows the result above the Send button, or hides it for null. */
    private void showStatus(ContactSender.Result result) {
        status.removeAllViews();
        if (result == null) { status.setVisibility(View.GONE); return; }
        LinearLayout banner;
        if (result == ContactSender.Result.SENT) {
            banner = Banners.suggestion(this, R.string.contact_sent_title);
            Banners.text(banner, getText(R.string.contact_sent_body));
        } else {
            banner = Banners.warning(this, R.string.contact_failed_title);
            int body = result == ContactSender.Result.OFFLINE ? R.string.contact_failed_offline
                : result == ContactSender.Result.RATE_LIMITED ? R.string.contact_failed_busy
                : result == ContactSender.Result.INVALID ? R.string.contact_failed_invalid
                : R.string.contact_failed_server;
            Banners.text(banner, getText(body));
            Banners.action(banner, R.string.contact_email_instead, this::emailDraft);
        }
        status.addView(banner);
        status.setVisibility(View.VISIBLE);
        banner.announceForAccessibility(getString(result == ContactSender.Result.SENT
            ? R.string.contact_sent_title : R.string.contact_failed_title));
        scrollTo(status, null);
    }

    /** Opens an email to the developer with what was entered, for when the form cannot send. */
    private void emailDraft() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + getString(R.string.contact_email)));
        intent.putExtra(Intent.EXTRA_SUBJECT, "[" + getString(R.string.app_name) + "] " + text(subject));
        String body = text(message);
        if (includeVersions.isChecked()) body += "\n\n" + appVersion();
        if (includeDevice.isChecked()) body += (includeVersions.isChecked() ? "\n" : "\n\n") + deviceSummary();
        intent.putExtra(Intent.EXTRA_TEXT, body);
        launchExternal(intent);
    }

    private String versionName() {
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            return info.versionName + " (" + code + ")";
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    /** What Include device info sends: model, OS version such as One UI 9.0, Android version, and API level. */
    private String deviceSummary() {
        return ContactSender.Device.current().summary();
    }

    private boolean chinese() {
        return "zh".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
    }

    private static String text(EditText field) { return field.getText().toString().trim(); }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) getSystemService(android.view.inputmethod.InputMethodManager.class)
            .hideSoftInputFromWindow(focus.getWindowToken(), 0);
    }
}
