package cc.holey.linenotificationenhancer;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Decides which sticker image addresses from LINE notifications the app may download. */
final class StickerUrls {
    /** LINE's notification extra with the public image address of a sticker message. */
    static final String EXTRA = "line.sticker.url";
    static final int MAX_LENGTH = 512;
    /** LINE's public content delivery domain; subdomains are allowed. */
    private static final String[] HOSTS = {"line-scdn.net"};
    private StickerUrls() { }

    /** Returns the address if it is an HTTPS address on LINE's sticker host, otherwise null. */
    static String valid(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_LENGTH) return null;
        // Addresses must be plain ASCII, so the stored length in bytes equals the checked length.
        for (int i = 0; i < value.length(); i++) if (value.charAt(i) <= ' ' || value.charAt(i) >= 0x7f) return null;
        URI uri;
        try { uri = new URI(value); } catch (URISyntaxException invalid) { return null; }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getRawUserInfo() != null
                || uri.getPort() != -1 && uri.getPort() != 443) return null;
        String host = uri.getHost();
        if (host == null) return null;
        host = host.toLowerCase(Locale.ROOT);
        for (String allowed : HOSTS)
            if (host.equals(allowed) || host.endsWith("." + allowed)) return value;
        return null;
    }
}
