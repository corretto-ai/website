package ai.corretto.site;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import java.nio.file.*;

/** Pictures of the built site for a person to look at, in target/look. */
final class Look {
    private Look() {}
    public static void main(String[] args) throws Exception {
        var server=Browser.serve(Browser.DIST,0);
        String home="http://127.0.0.1:"+server.getAddress().getPort();
        Files.createDirectories(Path.of("target/look"));
        try (var playwright=Playwright.create(); var browser=Browser.open(playwright)) {
            for (var look:new String[][]{{"desktop","/","1440","DARK","light"},{"dark","/it/","1440","LIGHT","dark"},{"phone","/it/","390","LIGHT","light"},{"coffee","/","1280","DARK","rainglow-coffee"}}) {
                var context=browser.newContext(new com.microsoft.playwright.Browser.NewContextOptions().setViewportSize(Integer.parseInt(look[2]),900).setColorScheme(ColorScheme.valueOf(look[3])).setReducedMotion(ReducedMotion.REDUCE));
                context.addInitScript("localStorage.setItem('corretto:theme','"+look[4]+"')");
                var page=context.newPage();
                page.navigate(home+look[1]);
                page.screenshot(new com.microsoft.playwright.Page.ScreenshotOptions().setFullPage(true).setPath(Path.of("target/look/"+look[0]+".png")));
                context.close();
            }
            var page=browser.newPage();
            page.navigate(home+"/");
            page.locator(".top .palette").click();
            page.screenshot(new com.microsoft.playwright.Page.ScreenshotOptions().setPath(Path.of("target/look/dialog.png")));
        } finally { server.stop(0); }
    }
}
