package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Sends a message from Report or suggest to the developer's contact API on holey.cc, which forwards it through
 * Telegram and does not save it. Nothing is sent until the person taps Send. Screenshot demo mode never goes
 * online: it reports success after a short pause.
 */
final class ContactSender {
    enum Result { SENT, INVALID, RATE_LIMITED, FAILED, OFFLINE }

    static final int NAME_MAX = 100, EMAIL_MAX = 254, SUBJECT_MAX = 150, MESSAGE_MAX = 3000;
    private static final int TIMEOUT_MS = 20_000;
    private static final ExecutorService SENDS = Executors.newSingleThreadExecutor();
    private ContactSender() { }

    /** The device details Include device info sends. */
    static final class Device {
        /** The OS version is null on stock Android, where the Android version already describes the system. */
        final String model, osVersion, androidVersion;
        final int apiLevel;
        Device(String model, String osVersion, String androidVersion, int apiLevel) {
            this.model = model; this.osVersion = osVersion; this.androidVersion = androidVersion; this.apiLevel = apiLevel;
        }

        static Device current() {
            String os = OsVersions.describe(android.os.Build.MANUFACTURER, Device::property);
            return new Device(clip(OsVersions.deviceModel(android.os.Build.MANUFACTURER, android.os.Build.MODEL)), os == null ? null : clip(os),
                clip(android.os.Build.VERSION.RELEASE), android.os.Build.VERSION.SDK_INT);
        }

        /** A read-only system property, or "" when it is unset or cannot be read. */
        // Manufacturer skin versions have no common public API. Omit the optional value if access is blocked.
        @android.annotation.SuppressLint("PrivateApi")
        private static String property(String key) {
            try {
                Object value = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, key);
                return value instanceof String ? (String) value : "";
            } catch (ReflectiveOperationException | RuntimeException e) {
                return "";
            }
        }

        /** Model, OS version when the manufacturer has one, Android version, and API level, separated by dots. */
        String summary() {
            StringBuilder text = new StringBuilder(model);
            if (osVersion != null) text.append(" · ").append(osVersion);
            return text.append(" · Android ").append(androidVersion).append(" · API ").append(apiLevel).toString();
        }

        /** One line of at most 64 characters, as the contact API accepts. */
        static String clip(String value) {
            String line = value == null ? "" : value.replaceAll("\\p{Cntrl}", " ").trim();
            return line.length() > 64 ? line.substring(0, 64) : line;
        }
    }

    /** A message to send; the name is null when left empty, and the app version and device when not included. */
    static final class Message {
        final String name, email, subject, body, appVersion, locale;
        final Device device;
        Message(String name, String email, String subject, String body, String appVersion, Device device, String locale) {
            this.name = name; this.email = email; this.subject = subject; this.body = body;
            this.appVersion = appVersion; this.device = device; this.locale = locale;
        }
    }

    /** Sends in the background and reports the result on the main thread. */
    static void send(Context context, Message message, Consumer<Result> done) {
        Handler main = new Handler(Looper.getMainLooper());
        if (ScreenshotDemo.active()) { main.postDelayed(() -> done.accept(Result.SENT), 900); return; }
        String endpoint = context.getString(R.string.contact_api_url);
        SENDS.execute(() -> {
            Result result = post(endpoint, message);
            main.post(() -> done.accept(result));
        });
    }

    static Result resultFor(int status) {
        if (status >= 200 && status < 300) return Result.SENT;
        if (status == 400 || status == 413 || status == 415) return Result.INVALID;
        if (status == 429) return Result.RATE_LIMITED;
        return Result.FAILED;
    }

    private static Result post(String endpoint, Message message) {
        byte[] body;
        try {
            JSONObject json = new JSONObject()
                .put("email", message.email)
                .put("subject", message.subject).put("message", message.body)
                .put("locale", message.locale);
            if (message.name != null) json.put("name", message.name);
            if (message.appVersion != null) json.put("appVersion", message.appVersion);
            if (message.device != null) {
                json.put("device", message.device.model).put("androidVersion", message.device.androidVersion)
                    .put("apiLevel", message.device.apiLevel);
                if (message.device.osVersion != null) json.put("osVersion", message.device.osVersion);
            }
            body = json.toString().getBytes(StandardCharsets.UTF_8);
        } catch (JSONException impossible) {
            return Result.INVALID;
        }
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setConnectTimeout(TIMEOUT_MS); connection.setReadTimeout(TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false); connection.setUseCaches(false);
            connection.setRequestMethod("POST"); connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) { output.write(body); }
            int status = connection.getResponseCode();
            drain(status < 400 ? connection.getInputStream() : connection.getErrorStream());
            return resultFor(status);
        } catch (IOException | RuntimeException e) {
            return Result.OFFLINE;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    /** Reads a short reply so the connection closes cleanly; its content is not needed. */
    private static void drain(InputStream input) {
        if (input == null) return;
        try (InputStream in = input) {
            byte[] buffer = new byte[4096];
            int total = 0, read;
            while (total < 64 * 1024 && (read = in.read(buffer)) != -1) total += read;
        } catch (IOException ignored) {
            // The status code already decided the result.
        }
    }
}
