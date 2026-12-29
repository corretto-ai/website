package ai.corretto.site;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import java.nio.file.*;
import java.util.*;

/** Draws the coordinated images from the mark, the palette and the first screen of the built site: share images, icon, avatar and GitHub banners. */
final class Art {
    private Art() {}
    private static final String MARK="""
        <svg viewBox="3 1.200 18 18.800" fill="none"><path d="M4 8h12v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z" fill="currentColor"/><path d="M16 9.500h1.500a2.500 2.500 0 0 1 0 5H16M8 2.500c-1 1 1 1.700 0 3M12 2.500c-1 1 1 1.700 0 3" stroke="currentColor" stroke-width="1.700" stroke-linecap="round"/></svg>""";
    private static final String CSS="""
        *{box-sizing:border-box;margin:0} body{font-family:-apple-system,BlinkMacSystemFont,sans-serif;overflow:hidden;background:#14231f;color:#fff}
        .banner{position:relative;width:100vw;height:100vh;overflow:hidden;background:#11151c;color:#d8dee9}
        .banner.light{background:#f4f4f0;color:#1d2632}
        .brand{display:flex;align-items:center;gap:.32em;font-weight:750;letter-spacing:-.035em} .brand svg{height:1.12em}
        h1{font-weight:720;letter-spacing:-.035em;line-height:1.08}
        img{position:absolute;border-radius:12px;box-shadow:0 20px 60px #0007}
        .light img{box-shadow:0 20px 50px #1d263233}
        .avatar{width:100vw;height:100vh;display:grid;place-items:center;background:#14231f} .avatar svg{width:62%;transform:translate(2%,-1%)}
        """;
    public static void main(String[] args) throws Exception {
        var web=Path.of("src/main/web/images");
        var github=Path.of("src/art/github");
        Files.createDirectories(github);
        Files.createDirectories(Path.of("target/art"));
        var server=Browser.serve(Browser.DIST,0);
        try (var playwright=Playwright.create(); var browser=Browser.open(playwright)) {
            String home="http://127.0.0.1:"+server.getAddress().getPort();
            for (String tone:List.of("light","dark")) for (var page:List.of(Page.HOME,Page.HOME_IT)) photograph(browser,home+page.path,tone,Path.of("target/art/board-"+tone+(page.italian ? "-it" : "")+".png"));
            for (var page:List.of(Page.HOME,Page.HOME_IT))
                draw(browser,web.resolve("share-"+(page.italian ? "it" : "en")+".png"),1200,630,1,banner("light",page.copy().headline(),54,64,520,"board-light"+(page.italian ? "-it" : ""),620,120,1000));
            draw(browser,web.resolve("icon-180.png"),180,180,1,"<div class=avatar>"+MARK+"</div>");
            draw(browser,github.resolve("avatar.png"),500,500,1,"<div class=avatar>"+MARK+"</div>");
            draw(browser,github.resolve("social-preview.png"),1280,640,1,banner("light",Page.HOME.copy().headline(),56,72,540,"board-light",660,120,1040));
            for (String tone:List.of("light","dark"))
                draw(browser,github.resolve("banner-"+tone+".png"),1280,400,2,banner(tone,"Agents build it. Another agent checks it. You keep the last word.",42,56,500,"board-"+tone,610,60,960));
        } finally { server.stop(0); }
    }
    private static void photograph(com.microsoft.playwright.Browser browser, String address, String theme, Path to) {
        try (var context=browser.newContext(new com.microsoft.playwright.Browser.NewContextOptions().setViewportSize(1280,900).setDeviceScaleFactor(2))) {
            context.addInitScript("localStorage.setItem('corretto:theme','"+theme+"')");
            var page=context.newPage();
            page.navigate(address);
            page.locator(".hero-shot .screen").screenshot(new Locator.ScreenshotOptions().setPath(to));
        }
    }
    private static String banner(String tone, String headline, int size, int left, int width, String screen, int x, int y, int wide) throws Exception {
        String image=Base64.getEncoder().encodeToString(Files.readAllBytes(Path.of("target/art/"+screen+".png")));
        return """
            <div class="banner %s"><div style="position:absolute;left:%dpx;top:0;bottom:0;width:%dpx;display:flex;flex-direction:column;justify-content:center;gap:%dpx">
            <div class="brand" style="font-size:%dpx">%s Corretto</div><h1 style="font-size:%dpx">%s</h1></div>
            <img src="data:image/png;base64,%s" style="left:%dpx;top:%dpx;width:%dpx"></div>"""
            .formatted(tone,left,width,size/2,(int)(size*.72),MARK,size,headline,image,x,y,wide);
    }
    private static void draw(com.microsoft.playwright.Browser browser, Path to, int width, int height, int scale, String body) {
        try (var context=browser.newContext(new com.microsoft.playwright.Browser.NewContextOptions().setViewportSize(width,height).setDeviceScaleFactor(scale))) {
            var page=context.newPage();
            page.setContent("<!doctype html><meta charset=utf-8><style>"+CSS+"</style>"+body,new com.microsoft.playwright.Page.SetContentOptions().setWaitUntil(WaitUntilState.LOAD));
            page.screenshot(new com.microsoft.playwright.Page.ScreenshotOptions().setPath(to));
        }
    }
}
