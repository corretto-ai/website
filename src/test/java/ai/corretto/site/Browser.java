package ai.corretto.site;

import com.microsoft.playwright.*;
import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.concurrent.Executors;

/** The browser and the local server the tools and the checks share. */
final class Browser {
    private Browser() {}
    static final Path DIST=Path.of("dist");
    static com.microsoft.playwright.Browser open(Playwright playwright) {
        var options=new BrowserType.LaunchOptions();
        String chromium=System.getenv("CHROMIUM");
        if (chromium!=null) options.setExecutablePath(Path.of(chromium));
        return playwright.chromium().launch(options);
    }
    /** Serves a folder like Cloudflare Pages: folders have an index, unknown addresses get 404.html, _headers applies. */
    static HttpServer serve(Path folder, int port) throws Exception {
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",port),0);
        var headers=Files.exists(folder.resolve("_headers")) ? Files.readAllLines(folder.resolve("_headers")) : java.util.List.<String>of();
        server.createContext("/",exchange -> {
            try (exchange) {
                String path=exchange.getRequestURI().getPath();
                var file=folder.resolve(path.substring(1)).normalize();
                if (path.endsWith("/")) file=file.resolve("index.html");
                boolean found=file.startsWith(folder) && Files.isRegularFile(file) && !path.equals("/_headers");
                if (!found) file=folder.resolve("404.html");
                boolean all=false;
                for (String line:headers) {
                    if (!line.startsWith(" ")) all=line.equals("/*");
                    else if (all && !line.contains("Strict-Transport")) { int colon=line.indexOf(':'); exchange.getResponseHeaders().set(line.substring(0,colon).strip(),line.substring(colon+1).strip()); }
                }
                exchange.getResponseHeaders().set("Content-Type",type(file.toString()));
                byte[] body=Files.exists(file) ? Files.readAllBytes(file) : new byte[0];
                exchange.sendResponseHeaders(found ? 200 : 404,body.length==0 ? -1 : body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server;
    }
    private static String type(String name) {
        return switch (name.substring(name.lastIndexOf('.')+1)) {
            case "html" -> "text/html; charset=utf-8"; case "css" -> "text/css; charset=utf-8"; case "js" -> "text/javascript; charset=utf-8";
            case "svg" -> "image/svg+xml"; case "png" -> "image/png"; case "webp" -> "image/webp"; case "xml" -> "application/xml"; default -> "text/plain; charset=utf-8";
        };
    }
    /** Look at the site by hand: scripts/tool Browser, then open http://127.0.0.1:4190. */
    public static void main(String[] args) throws Exception {
        serve(DIST,4190);
        System.out.println("http://127.0.0.1:4190");
        Thread.currentThread().join();
    }
}
