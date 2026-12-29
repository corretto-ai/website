package ai.corretto.site;

import jx.react.React;

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        React.mountStrict("root",App.JX,new App.Props(Page.of(Dom.page())));
    }
}
