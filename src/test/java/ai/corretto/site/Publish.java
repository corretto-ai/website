package ai.corretto.site;

import com.microsoft.playwright.Playwright;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Writes dist/: one HTML file per page, with the content a browser rendered, so it reads without JavaScript too. */
final class Publish {
    private Publish() {}
    private static final Path DIST=Browser.DIST, WEB=Path.of("src/main/web");
    public static void main(String[] args) throws Exception {
        if (Files.exists(DIST)) try (var old=Files.walk(DIST)) { for (var p:old.sorted(Comparator.reverseOrder()).toList()) Files.delete(p); }
        try (var files=Files.walk(WEB)) {
            for (var p:files.filter(Files::isRegularFile).toList()) {
                if (p.toString().endsWith(".css") || p.endsWith(".DS_Store")) continue;
                var to=DIST.resolve(WEB.relativize(p));
                Files.createDirectories(to.getParent());
                Files.copy(p,to);
            }
        }
        Files.createDirectories(DIST.resolve("assets"));
        String css=asset("site","css",minify(WEB.resolve("site.css"),"css")+minify(WEB.resolve("themes.css"),"css"));
        // The first script has to run by itself: TeaVM only defines main.
        String theme=asset("theme","js","(function(){"+Files.readString(Path.of("target/first-paint/theme.js"))+"\nmain([]);})();");
        String application=asset("application","js",minify(Path.of("target/jx/browser/entry.mjs"),"js"));
        for (var page:Page.values()) write(page,"",css,theme,application);
        var server=Browser.serve(DIST,0);
        try (var playwright=Playwright.create(); var browser=Browser.open(playwright)) {
            for (var page:Page.values()) {
                var tab=browser.newPage();
                tab.navigate("http://127.0.0.1:"+server.getAddress().getPort()+page.path);
                tab.locator("#content h1").waitFor();
                write(page,tab.locator("#root").innerHTML(),css,theme,application);
                tab.close();
            }
        } finally { server.stop(0); }
        var map=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (var page:Page.values()) if (page!=Page.MISSING) map.append("<url><loc>").append(Page.ORIGIN).append(page.path).append("</loc></url>\n");
        Files.writeString(DIST.resolve("sitemap.xml"),map.append("</urlset>\n"));
        try (var files=Files.walk(DIST)) { for (var p:files.filter(Files::isRegularFile).sorted().toList()) System.out.printf("%8d %s%n",Files.size(p),p); }
    }
    private static String asset(String name, String kind, String content) throws Exception {
        String mark=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes("UTF-8"))).substring(0,10);
        String path="/assets/"+name+"-"+mark+"."+kind;
        Files.writeString(DIST.resolve(path.substring(1)),content);
        return path;
    }
    private static String minify(Path file, String loader) throws Exception {
        var command=new ArrayList<>(List.of("node_modules/.bin/esbuild",file.toString(),"--minify","--legal-comments=inline","--charset=utf8","--log-level=error"));
        if (loader.equals("js")) command.addAll(List.of("--format=esm","--bundle","--define:process.env.NODE_ENV=\"production\""));
        var process=new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        String out=new String(process.getInputStream().readAllBytes(),"UTF-8");
        if (process.waitFor()!=0) throw new IllegalStateException("esbuild refused "+file);
        return out;
    }
    // email_off: otherwise Cloudflare hides the address from readers without JavaScript.
    private static void write(Page page, String content, String css, String theme, String application) throws Exception {
        String language=page.italian ? "it" : "en";
        String links=page==Page.MISSING ? "<meta name=\"robots\" content=\"noindex\">\n" : """
            <link rel="canonical" href="%s">
            <link rel="alternate" hreflang="%s" href="%s">
            <link rel="alternate" hreflang="%s" href="%s">
            <link rel="alternate" hreflang="x-default" href="%s">
            """.formatted(Page.ORIGIN+page.path,language,Page.ORIGIN+page.path,page.italian ? "en" : "it",Page.ORIGIN+page.other().path,Page.ORIGIN+(page.italian ? page.other() : page).path);
        String html="""
            <!doctype html>
            <html lang="%s" data-theme="light">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <title>%s</title>
            <meta name="description" content="%s">
            %s<meta property="og:type" content="website">
            <meta property="og:site_name" content="Corretto">
            <meta property="og:title" content="%2$s">
            <meta property="og:description" content="%3$s">
            <meta property="og:url" content="%s">
            <meta property="og:locale" content="%s">
            <meta property="og:image" content="%s">
            <meta property="og:image:width" content="1200">
            <meta property="og:image:height" content="630">
            <meta name="twitter:card" content="summary_large_image">
            <link rel="icon" href="/favicon.svg" type="image/svg+xml">
            <link rel="apple-touch-icon" href="/images/icon-180.png">
            <link rel="stylesheet" href="%s">
            <script src="%s"></script>
            <script type="module" src="%s"></script>
            </head>
            <body><!--email_off--><div id="root" data-page="%s">%s</div><!--/email_off--></body>
            </html>
            """.formatted(language,escape(page.title()),escape(page.description()),links,Page.ORIGIN+page.path,page.italian ? "it_IT" : "en_US",
                Page.ORIGIN+"/images/share-"+language+".png",css,theme,application,page.name(),content);
        var file=DIST.resolve((page.path.endsWith("/") ? page.path+"index.html" : page.path).substring(1));
        Files.createDirectories(file.getParent()==null ? DIST : file.getParent());
        Files.writeString(file,html);
    }
    private static String escape(String text) { return text.replace("&","&amp;").replace("\"","&quot;").replace("<","&lt;"); }
}
