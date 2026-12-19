package cc.holey.linenotificationenhancer;

public final class StickerUrlsTest {
    public static void main(String[] args) {
        String sticker = "https://stickershop.line-scdn.net/stickershop/v1/sticker/13/android/sticker.png";
        assert sticker.equals(StickerUrls.valid(sticker)) : "LINE sticker server is accepted";
        assert StickerUrls.valid("https://line-scdn.net/a.png") != null : "Bare LINE content domain is accepted";
        assert StickerUrls.valid("https://STICKERSHOP.LINE-SCDN.NET/a.png") != null : "Host comparison ignores case";
        assert StickerUrls.valid("https://stickershop.line-scdn.net:443/a.png") != null : "Default HTTPS port is accepted";
        assert StickerUrls.valid("http://stickershop.line-scdn.net/a.png") == null : "Plain HTTP is rejected";
        assert StickerUrls.valid("https://stickershop.line-scdn.net.example.com/a.png") == null : "Look-alike suffix is rejected";
        assert StickerUrls.valid("https://evilline-scdn.net/a.png") == null : "Domain must match on a label boundary";
        assert StickerUrls.valid("https://user@stickershop.line-scdn.net/a.png") == null : "User info is rejected";
        assert StickerUrls.valid("https://stickershop.line-scdn.net:8443/a.png") == null : "Other ports are rejected";
        assert StickerUrls.valid("content://stickershop.line-scdn.net/a.png") == null : "Other schemes are rejected";
        assert StickerUrls.valid("https://stickershop.line-scdn.net/ä.png") == null : "Non-ASCII addresses are rejected";
        assert StickerUrls.valid("https://stickershop.line-scdn.net/a b.png") == null : "Spaces are rejected";
        assert StickerUrls.valid("https://stickershop.line-scdn.net/" + "a".repeat(StickerUrls.MAX_LENGTH)) == null : "Overlong addresses are rejected";
        assert StickerUrls.valid("") == null && StickerUrls.valid(null) == null : "Missing addresses are rejected";
        assert StickerUrls.valid("not a url") == null : "Malformed addresses are rejected";
        System.out.println("StickerUrlsTest passed");
    }
}
