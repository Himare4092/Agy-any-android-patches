package agy.local;

import android.content.Context;
import android.webkit.WebView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class AppLanguage {
    private static volatile String cachedScript;

    private static final String ENGINE =
        "(function(DICT){"
        + "if(!DICT||window.__agyI18nInstalled)return;"
        + "window.__agyI18nInstalled=true;"
        + "var SKIP_TAGS={CODE:1,PRE:1,SCRIPT:1,STYLE:1,TEXTAREA:1,INPUT:1,SVG:1,NOSCRIPT:1,KBD:1,SAMP:1,VAR:1};"
        + "var SKIP_SEL='[contenteditable=\"true\"],[data-lexical-editor=\"true\"],.monaco-editor,.cm-editor,.xterm,[data-agy-no-i18n=\"true\"]';"
        + "var ATTRS=['placeholder','aria-label','title','data-tooltip-content'];"
        + "function isSkipped(el){"
        + "while(el&&el.nodeType===1){"
        + "if(SKIP_TAGS[el.tagName])return true;"
        + "if(el.matches&&el.matches(SKIP_SEL))return true;"
        + "el=el.parentElement;"
        + "}"
        + "return false;"
        + "}"
        + "function lookup(s){"
        + "if(!s||s.length>500)return null;"
        + "var t=s.trim();"
        + "if(!t)return null;"
        + "var v=DICT[t];"
        + "if(v!==undefined)return v;"
        + "if(DICT[s]!==undefined)return DICT[s];"
        + "return null;"
        + "}"
        + "function translateText(node){"
        + "var raw=node.nodeValue;"
        + "if(!raw||raw.length>500)return;"
        + "var parent=node.parentElement;"
        + "if(!parent||isSkipped(parent))return;"
        + "var trimmed=raw.trim();"
        + "if(!trimmed)return;"
        + "var tr=DICT[trimmed];"
        + "if(tr===undefined)tr=DICT[raw];"
        + "if(tr===undefined)return;"
        + "var lead=raw.slice(0,raw.indexOf(trimmed));"
        + "var trail=raw.slice(raw.indexOf(trimmed)+trimmed.length);"
        + "var next=(DICT[raw]!==undefined)?tr:(lead+tr+trail);"
        + "if(next!==raw)node.nodeValue=next;"
        + "}"
        + "function translateAttrs(el){"
        + "if(!el||el.nodeType!==1||SKIP_TAGS[el.tagName])return;"
        + "if(el.matches&&el.matches(SKIP_SEL))return;"
        + "for(var i=0;i<ATTRS.length;i++){"
        + "var a=ATTRS[i];"
        + "var val=el.getAttribute(a);"
        + "if(!val)continue;"
        + "var tr=lookup(val);"
        + "if(tr!==null&&tr!==val)el.setAttribute(a,tr);"
        + "}"
        + "}"
        + "function walk(root){"
        + "if(!root)return;"
        + "if(root.nodeType===3){translateText(root);return;}"
        + "if(root.nodeType!==1)return;"
        + "if(isSkipped(root))return;"
        + "translateAttrs(root);"
        + "var walker=document.createTreeWalker(root,NodeFilter.SHOW_ELEMENT|NodeFilter.SHOW_TEXT,null);"
        + "var n;"
        + "while((n=walker.nextNode())){"
        + "if(n.nodeType===3){translateText(n);}"
        + "else if(n.nodeType===1){translateAttrs(n);}"
        + "}"
        + "}"
        + "var pending=new Set();"
        + "var scheduled=false;"
        + "function flush(){"
        + "scheduled=false;"
        + "var list=Array.from(pending);"
        + "pending.clear();"
        + "for(var i=0;i<list.length;i++)walk(list[i]);"
        + "}"
        + "function schedule(node){"
        + "if(!node)return;"
        + "pending.add(node);"
        + "if(!scheduled){scheduled=true;requestAnimationFrame(flush);}"
        + "}"
        + "function start(){"
        + "var root=document.body||document.documentElement;"
        + "if(!root)return;"
        + "walk(root);"
        + "var obs=new MutationObserver(function(muts){"
        + "for(var i=0;i<muts.length;i++){"
        + "var m=muts[i];"
        + "if(m.type==='characterData'){schedule(m.target);}"
        + "else if(m.type==='attributes'){translateAttrs(m.target);}"
        + "else if(m.type==='childList'){"
        + "for(var j=0;j<m.addedNodes.length;j++)schedule(m.addedNodes[j]);"
        + "}"
        + "}"
        + "});"
        + "obs.observe(root,{childList:true,subtree:true,characterData:true,attributes:true,attributeFilter:ATTRS});"
        + "}"
        + "if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',start,{once:true});}"
        + "else{start();}"
        + "})(";

    private AppLanguage() {}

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
        String script = loadScript(webView.getContext());
        if (script != null) {
            webView.evaluateJavascript(script, null);
        }
    }

    private static String loadScript(Context context) {
        String existing = cachedScript;
        if (existing != null) {
            return existing;
        }
        if (context == null) {
            return null;
        }
        synchronized (AppLanguage.class) {
            if (cachedScript != null) {
                return cachedScript;
            }
            try (InputStream in = context.getAssets().open("agy_i18n.json")) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                String json = new String(out.toByteArray(), StandardCharsets.UTF_8)
                    .replace("\u2028", "\\u2028")
                    .replace("\u2029", "\\u2029");
                cachedScript = ENGINE + json + ");";
                return cachedScript;
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
