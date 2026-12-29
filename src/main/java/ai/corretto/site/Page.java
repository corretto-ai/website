package ai.corretto.site;

/** The addresses of the site. Each one is written as its own HTML file. */
public enum Page {
    HOME("/",false), HOME_IT("/it/",true), PRIVACY("/privacy/",false), PRIVACY_IT("/it/privacy/",true), MISSING("/404.html",false);
    public static final String ORIGIN="https://corretto.ai", EMAIL="info@corretto.ai", GITHUB="https://github.com/corretto-ai";
    public final String path;
    public final boolean italian;
    Page(String path, boolean italian) { this.path=path; this.italian=italian; }
    public static Page of(String name) { return valueOf(name); }
    public boolean home() { return this==HOME || this==HOME_IT; }
    public boolean privacy() { return this==PRIVACY || this==PRIVACY_IT; }
    public Copy copy() { return italian ? Italian.COPY : English.COPY; }
    /** The same page in the other language. */
    public Page other() {
        return switch (this) { case HOME, MISSING -> HOME_IT; case HOME_IT -> HOME; case PRIVACY -> PRIVACY_IT; case PRIVACY_IT -> PRIVACY; };
    }
    public Page front() { return italian ? HOME_IT : HOME; }
    public String title() { return privacy() ? copy().privacyTitle()+" · Corretto" : this==MISSING ? "Page not found · Corretto" : copy().title(); }
    public String description() { return privacy() ? copy().privacyDescription() : copy().description(); }
}
