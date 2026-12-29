package ai.corretto.site;

import static org.junit.jupiter.api.Assertions.*;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import com.sun.net.httpserver.HttpServer;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;

/** The built site in a real browser. Run scripts/build first. */
class SiteTest {
    static HttpServer server;
    static String home;
    Playwright playwright;
    com.microsoft.playwright.Browser browser;
    final List<String> problems=new CopyOnWriteArrayList<>();
    @BeforeAll static void serve() throws Exception { server=Browser.serve(Browser.DIST,0); home="http://127.0.0.1:"+server.getAddress().getPort(); }
    @AfterAll static void stop() { server.stop(0); }
    @BeforeEach void open() { playwright=Playwright.create(); browser=Browser.open(playwright); }
    @AfterEach void close() { playwright.close(); }
    com.microsoft.playwright.Page tab(int width, ColorScheme tone, boolean script) {
        var page=browser.newContext(new com.microsoft.playwright.Browser.NewContextOptions().setViewportSize(width,900).setColorScheme(tone).setJavaScriptEnabled(script).setReducedMotion(ReducedMotion.REDUCE)).newPage();
        page.onConsoleMessage(m -> { if (Set.of("error","warning").contains(m.type())) problems.add(page.url()+" "+m.text()); });
        page.onPageError(problems::add);
        return page;
    }
    static void until(java.util.function.BooleanSupplier met) {
        for (long end=System.currentTimeMillis()+30_000;!met.getAsBoolean();) {
            assertTrue(System.currentTimeMillis()<end,"waited 30 seconds");
            try { Thread.sleep(20); } catch (InterruptedException e) { throw new IllegalStateException(e); }
        }
    }
    /** The backgrounds of every screen on the page, which must be the surface colour of the current theme. */
    static String screens(com.microsoft.playwright.Page tab) {
        @SuppressWarnings("unchecked") var colours=(List<String>)tab.evaluate("""
            () => { const probe=document.createElement('i'); probe.className='s-panel'; document.body.append(probe); const surface=getComputedStyle(probe).backgroundColor; probe.remove();
              return [surface,...[...document.querySelectorAll('.screen .s-panel')].map(e => getComputedStyle(e).backgroundColor)]; }""");
        assertEquals(7,colours.size(),"the first screen and one for each of the five parts");
        assertEquals(1,Set.copyOf(colours).size(),"screens with other colours: "+colours);
        return colours.getFirst();
    }
    @Test void everyPageFitsEveryWidthWithoutErrors() {
        for (int width:new int[]{320,390,768,1024,1440}) for (var page:Page.values()) {
            var tab=tab(width,ColorScheme.LIGHT,true);
            tab.navigate(home+(page==Page.MISSING ? "/nowhere" : page.path));
            assertEquals(1,tab.locator("h1").count(),page.path);
            assertTrue((Boolean)tab.evaluate("document.documentElement.scrollWidth<=innerWidth"),page.path+" scrolls sideways at "+width);
            assertEquals(0,tab.evaluate("[...document.querySelectorAll('.s-page,.s-talk,.s-split>*,.s-row')].filter(e => e.clientWidth && e.scrollWidth>e.clientWidth).length"),page.path+" has a screen with cut content at "+width);
            assertEquals(page.italian ? "it" : "en",tab.locator("html").getAttribute("lang"));
            tab.context().close();
        }
        problems.removeIf(p -> p.contains("/nowhere") && p.contains("404"));
        assertEquals(List.of(),problems);
    }
    @Test void readsWithoutScript() {
        for (var page:Page.values()) {
            var tab=tab(1280,ColorScheme.LIGHT,false);
            tab.navigate(home+page.path);
            assertTrue(tab.locator("h1").isVisible());
            if (page.home()) for (var step:page.copy().steps()) assertTrue(tab.getByText(step.text()).isVisible());
            tab.context().close();
        }
    }
    @Test void linksLeadSomewhere() throws Exception {
        for (var page:Page.values()) {
            String html=Files.readString(Browser.DIST.resolve((page.path.endsWith("/") ? page.path+"index.html" : page.path).substring(1)));
            for (var found=Pattern.compile("(?:href|src|content|srcset)=\"(?:https://corretto\\.ai)?(/[^\"]*|#[^\"]*)\"").matcher(html);found.find();) {
                String link=found.group(1);
                String[] parts=link.split("#",2);
                String path=parts[0].isEmpty() ? page.path : parts[0];
                var file=Browser.DIST.resolve((path.endsWith("/") ? path+"index.html" : path).substring(1));
                assertTrue(Files.exists(file),page.path+" links to "+link);
                if (parts.length>1) assertTrue(Files.readString(file).contains("id=\""+parts[1]+"\""),page.path+" links to "+link);
            }
            assertFalse(html.contains("gmail.com"),"private address");
            assertFalse(html.contains("style=\""),"the content policy refuses inline styles");
        }
        String map=Files.readString(Browser.DIST.resolve("sitemap.xml"));
        for (var page:Page.values()) assertEquals(page!=Page.MISSING,map.contains("<loc>"+Page.ORIGIN+page.path+"</loc>"));
    }
    @Test void keepsTheChosenTheme() {
        var tab=tab(1280,ColorScheme.DARK,true);
        tab.navigate(home+"/");
        assertEquals("light",tab.locator("html").getAttribute("data-theme"),"light even when the system is dark");
        String light=screens(tab);
        var opener=tab.locator(".top .palette");
        opener.focus();
        tab.keyboard().press("Enter");
        var dialog=tab.getByRole(AriaRole.DIALOG);
        tab.keyboard().type("rosé pine dawn");
        assertEquals(1,dialog.locator(".theme").count());
        tab.keyboard().press("Tab"); tab.keyboard().press("Tab"); tab.keyboard().press("Tab"); tab.keyboard().press("Space");
        assertEquals("rose-pine-dawn",tab.locator("html").getAttribute("data-theme"));
        tab.keyboard().press("Escape");
        assertEquals("light",tab.locator("html").getAttribute("data-theme"));
        assertTrue((Boolean)opener.evaluate("e => e===document.activeElement"));
        for (int i=0;i<60;i++) tab.keyboard().press("Tab");
        tab.locator("#themes .theme[data-theme=dracula] input").check();
        assertNotEquals(light,screens(tab),"screens follow the theme");
        tab.locator("#themes .theme[data-theme=vscode-solarized-light] input").check();
        String solarized=screens(tab);
        tab.reload();
        assertEquals("vscode-solarized-light",tab.locator("html").getAttribute("data-theme"));
        assertEquals(solarized,screens(tab));
        tab.navigate(home+"/it/privacy/");
        assertEquals("vscode-solarized-light",tab.locator("html").getAttribute("data-theme"));
        assertEquals(List.of(),problems);
    }
    @Test void changesLanguageAndCopiesTheAddress() {
        var tab=tab(1280,ColorScheme.LIGHT,true);
        tab.navigate(home+"/");
        tab.locator(".language").click();
        assertTrue(tab.url().endsWith("/it/"));
        tab.context().grantPermissions(List.of("clipboard-read","clipboard-write"));
        tab.getByText("Copia indirizzo").click();
        tab.getByText("Indirizzo copiato").waitFor();
        assertEquals(Page.EMAIL,tab.evaluate("navigator.clipboard.readText()"));
        assertTrue(tab.locator(".address a").getAttribute("href").startsWith("mailto:info@corretto.ai?subject="));
    }
    /** On a slow phone line the captured text must be there long before the application. */
    @Test void showsTextFirstOnASlowLine() {
        var tab=tab(390,ColorScheme.LIGHT,true);
        var line=tab.context().newCDPSession(tab);
        line.send("Network.enable");
        var slow=new com.google.gson.JsonObject();
        slow.addProperty("offline",false); slow.addProperty("latency",150); slow.addProperty("downloadThroughput",200_000); slow.addProperty("uploadThroughput",90_000);
        line.send("Network.emulateNetworkConditions",slow);
        tab.navigate(home+"/",new com.microsoft.playwright.Page.NavigateOptions().setWaitUntil(WaitUntilState.COMMIT));
        until(() -> (Boolean)tab.evaluate("performance.getEntriesByName('first-contentful-paint').length>0"));
        double first=((Number)tab.evaluate("performance.getEntriesByName('first-contentful-paint')[0].startTime")).doubleValue();
        System.out.println("First text on a slow line: "+Math.round(first)+" ms, uncompressed files");
        assertTrue(first<3000,"first text after "+first+" ms");
    }
    /** Text against what is really behind it, in both tones of Corretto's own colours and in every theme. */
    @Test void everyThemeCanBeRead() throws Exception {
        var ids=new ArrayList<>(List.of("corretto","corretto-dark"));
        Themes.ALL.forEach(t -> ids.add(t.id()));
        var tab=tab(1280,ColorScheme.LIGHT,true);
        tab.navigate(home+"/");
        var failures=new ArrayList<String>();
        for (String id:ids) {
            tab.emulateMedia(new com.microsoft.playwright.Page.EmulateMediaOptions().setColorScheme(id.equals("corretto-dark") ? ColorScheme.DARK : ColorScheme.LIGHT));
            @SuppressWarnings("unchecked") var weak=(List<String>)tab.evaluate("""
                id => { document.documentElement.dataset.theme=id;
                  const c=document.createElement('canvas').getContext('2d',{willReadFrequently:true});
                  const rgb=s => { c.clearRect(0,0,1,1); c.fillStyle=s; c.fillRect(0,0,1,1); return [...c.getImageData(0,0,1,1).data]; };
                  const light=v => { const [r,g,b]=v.map(x => { x/=255; return x<=.04045?x/12.92:((x+.055)/1.055)**2.4; }); return .2126*r+.7152*g+.0722*b; };
                  const out=new Set();
                  for (const e of document.querySelectorAll('h1,h2,h3,h4,p,a,li,dt,dd,b,i,em,span,time,.s-field,.s-team,small,summary,button,figcaption,.ticket-note')) {
                    if (e.closest('.theme')||e.closest('.skip')||!e.textContent.trim()) continue;
                    let b=e; while (b && rgb(getComputedStyle(b).backgroundColor)[3]===0) b=b.parentElement;
                    const x=light(rgb(getComputedStyle(e).color).slice(0,3)),y=light(rgb(getComputedStyle(b||document.body).backgroundColor).slice(0,3));
                    const ratio=(Math.max(x,y)+.05)/(Math.min(x,y)+.05);
                    if (ratio<4.5) out.add(id+' '+e.tagName+'.'+(e.className||e.parentElement.className)+' '+ratio.toFixed(2));
                  } return [...out]; }""",id.replace("-dark",id.equals("corretto-dark") ? "" : "-dark"));
            failures.addAll(weak);
        }
        assertEquals(List.of(),failures);
    }
}
