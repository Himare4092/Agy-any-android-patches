package agy.local;

import android.webkit.WebView;

public final class TouchEffort {
    private static final String SCRIPT =
        "(function(){"
        + "if(window.__agyTouchEffortInstalled)return;"
        + "window.__agyTouchEffortInstalled=true;"
        + "var lastType='',lastTime=0;"
        + "document.addEventListener('pointerdown',function(e){"
        + "lastType=e.pointerType||'';lastTime=Date.now();"
        + "},true);"
        + "document.addEventListener('touchstart',function(){"
        + "lastType='touch';lastTime=Date.now();"
        + "},true);"
        + "document.addEventListener('click',function(e){"
        + "var pt=e.pointerType||((Date.now()-lastTime<1500)?lastType:'');"
        + "if(pt!=='touch'&&pt!=='pen')return;"
        + "var t=e.target;"
        + "if(!(t instanceof Element))return;"
        + "var item=t.closest('[role=\"menuitem\"],.agy-overlay-item');"
        + "if(!item)return;"
        + "if(item.getAttribute('aria-disabled')==='true'||item.hasAttribute('disabled')||item.hasAttribute('data-disabled'))return;"
        + "if(!item.querySelector('[data-testid=\"model-selector-effort-group\"]'))return;"
        + "e.preventDefault();"
        + "e.stopPropagation();"
        + "e.stopImmediatePropagation();"
        + "},true);"
        + "})();";

    private TouchEffort() {}

    public static void install(WebView webView, String url) {
        if (webView == null || url == null) {
            return;
        }
        if (!url.startsWith("https://127.0.0.1:")
                && !url.startsWith("http://127.0.0.1:")
                && !url.startsWith("https://localhost:")
                && !url.startsWith("http://localhost:")) {
            return;
        }
        webView.evaluateJavascript(SCRIPT, null);
    }
}
