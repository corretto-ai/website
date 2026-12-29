package ai.corretto.site;

/** Runs in the page head, so a kept theme is there before anything is drawn. */
public final class FirstPaint {
    private FirstPaint() {}
    public static void main(String[] args) { Dom.restore(); }
}
