package ai.corretto.site;

import org.teavm.jso.*;

/** Small browser operations JX does not cover. */
public final class Dom {
    private Dom() {}
    /** The light theme of the new interface. It is also written in the HTML of every page. */
    public static final String DEFAULT="light";
    @JSFunctor public interface Call extends JSObject { void run(); }
    @JSFunctor public interface Copied extends JSObject { void done(boolean copied); }
    @JSBody(script="return document.getElementById('root').dataset.page;") public static native String page();
    @JSBody(params="id",script="document.documentElement.dataset.theme=id;") public static native void theme(String id);
    @JSBody(params="id",script="try { if (id==='light') localStorage.removeItem('corretto:theme'); else localStorage.setItem('corretto:theme',id); } catch (e) {}")
    public static native void keep(String id);
    @JSBody(script="try { return localStorage.getItem('corretto:theme') || ''; } catch (e) { return ''; }") private static native String kept();
    /** The browser may refuse storage. Then the site simply starts with its own theme. */
    @JSBody(script="try { var t=localStorage.getItem('corretto:theme'); if (t && /^[a-z0-9-]+$/.test(t)) document.documentElement.dataset.theme=t; } catch (e) {}")
    public static native void restore();
    /** The theme kept in this browser, or the usual one when there is none or it no longer exists. */
    public static String savedTheme() {
        String saved=kept();
        return Themes.ALL.stream().anyMatch(t -> t.id().equals(saved)) || saved.equals("corretto") ? saved : DEFAULT;
    }
    @JSBody(params={"text","then"},script="if (!navigator.clipboard) { then(false); return; } navigator.clipboard.writeText(text).then(function(){then(true);},function(){then(false);});")
    public static native void copy(String text, Copied then);
    @JSBody(params="id",script="var e=document.getElementById(id); if (e) e.scrollIntoView({block:'center'});") public static native void reveal(String id);
    /** Keeps Tab inside an open dialog, holds the page still and returns focus when it closes. */
    @JSBody(params="id",script="var before=document.activeElement,e=document.getElementById(id); document.documentElement.classList.add('held');"
        +"function items(){return Array.from(e.querySelectorAll('button,input,select,a[href]')).filter(function(x){return !x.disabled&&x.offsetParent&&(x.type!=='radio'||x.checked);});}"
        +"function tab(v){if(v.key!=='Tab')return;var a=items();if(!a.length)return;var f=a[0],l=a[a.length-1];"
        +"if(v.shiftKey&&document.activeElement===f){v.preventDefault();l.focus();}else if(!v.shiftKey&&document.activeElement===l){v.preventDefault();f.focus();}}"
        +"e.addEventListener('keydown',tab); if(!e.contains(document.activeElement)){var s=e.querySelector('input');if(s)s.focus();}"
        +"return function(){e.removeEventListener('keydown',tab);document.documentElement.classList.remove('held');if(before&&before.isConnected)before.focus();};")
    public static native Call trap(String id);
}
