package com.tyxy.kuai.runtime;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class Bridge {

    public static final String NAME = "kqNative";

    public interface Waiter {
        void on(int code, int res, Intent data);
    }

    private static final Map<Integer, Waiter> WAITERS = new HashMap<>();
    private static int seq = 7300;

    private final Activity act;
    private final String pkg;
    private final Api api;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView web;

    public Bridge(Activity act, String pkg) {
        this.act = act;
        this.pkg = pkg;
        this.api = new Api((Context) act, pkg);
    }

    public Bridge(Context c, String pkg) {
        this.act = c instanceof Activity ? (Activity) c : null;
        this.pkg = pkg;
        this.api = new Api(c, pkg);
    }

    public interface Hook {
        void err(String m);
    }

    private Hook hook;

    public void hook(Hook h) {
        hook = h;
    }

    public void bind(WebView w) {
        web = w;
    }

    private void jsErr(String m) {
        if (m == null) {
            return;
        }
        String t = m.trim();
        if (t.length() == 0) {
            return;
        }
        if (t.length() > 400) {
            t = t.substring(0, 400) + "…";
        }
        try {
            com.tyxy.kuai.KqApp.app.gate.audit(pkg, "js", "error", t);
        } catch (Throwable ignored) {
        }
        final String msg = t;
        if (hook != null) {
            com.tyxy.kuai.core.Task.ui(new Runnable() {
                @Override
                public void run() {
                    try {
                        hook.err(msg);
                    } catch (Throwable ignored) {
                    }
                }
            });
        }
    }

    @JavascriptInterface
    public String peek(String name) {
        try {
            if ("args".equals(name)) {
                return KqArg.info(pkg).toString();
            }
            if ("link".equals(name)) {
                return com.tyxy.kuai.data.Reg.linkable(pkg) ? "1" : "0";
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    @JavascriptInterface
    public String invoke(final String name, final String args, final String cbId) {
        if (name != null && (name.equals("__err") || name.equals("sys.erreport"))) {
            try {
                jsErr(new JSONObject(args == null || args.length() == 0 ? "{}" : args).optString("msg", ""));
            } catch (Throwable ignored) {
            }
            deliver(cbId, true, "{\"ok\":true}");
            return "1";
        }
        Runnable job = new Runnable() {
            @Override
            public void run() {
                Object r;
                try {
                    JSONObject a = args == null || args.length() == 0 ? new JSONObject() : new JSONObject(args);
                    r = api.call(name, a, Bridge.this, cbId);
                } catch (Throwable t) {
                    deliver(cbId, false, err(t));
                    return;
                }
                if (r == Api.ASYNC) {
                    return;
                }
                deliver(cbId, true, r instanceof String ? (String) r : r.toString());
            }
        };
        if (heavy(name)) {
            com.tyxy.kuai.core.Task.exec(job);
        } else {
            com.tyxy.kuai.core.Task.io(job);
        }
        return "1";
    }

    private static boolean heavy(String n) {
        if (n == null) {
            return false;
        }
        return n.startsWith("shell.") || n.startsWith("vpn.") || n.startsWith("screen.capture")
                || n.startsWith("dev.logcat") || n.startsWith("app.install") || n.startsWith("app.uninstall");
    }

    public void showError(final String msg) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (web == null) {
                    return;
                }
                String js = "(function(){var d=document.getElementById('__kqErr');"
                        + "if(!d){d=document.createElement('div');d.id='__kqErr';"
                        + "d.style.cssText='position:fixed;left:8px;right:8px;top:8px;z-index:2147483647;"
                        + "background:rgba(214,55,55,.95);color:#fff;font:12px/1.55 -apple-system,sans-serif;"
                        + "padding:10px 12px;border-radius:12px;box-shadow:0 6px 18px rgba(0,0,0,.35)';"
                        + "d.onclick=function(){d.remove()};document.body.appendChild(d)}"
                        + "d.textContent=" + JSONObject.quote(msg) + ";"
                        + "clearTimeout(d.__t);d.__t=setTimeout(function(){d.remove()},8000)})()";
                try {
                    web.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    public void deliver(final String cbId, final boolean ok, final String data) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (web == null) {
                    return;
                }
                String js = "__kqCb(" + JSONObject.quote(cbId) + "," + (ok ? "true" : "false") + "," + JSONObject.quote(data == null ? "" : data) + ")";
                try {
                    web.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private String err(Throwable t) {
        try {
            JSONObject o = new JSONObject();
            o.put("err", t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
            o.put("type", t.getClass().getSimpleName());
            return o.toString();
        } catch (Throwable x) {
            return "{\"err\":\"调用失败\"}";
        }
    }

    public Api api() {
        return api;
    }

    public String pkg() {
        return pkg;
    }

    public Activity act() {
        return act;
    }

    public static int watch(Waiter w) {
        int code = seq++;
        if (seq > 7999) {
            seq = 7300;
        }
        WAITERS.put(code, w);
        return code;
    }

    public static void unwatch(int code) {
        WAITERS.remove(code);
    }

    public static boolean onResult(int code, int res, Intent data) {
        Waiter w = WAITERS.remove(code);
        if (w == null) {
            return false;
        }
        try {
            w.on(code, res, data);
        } catch (Throwable ignored) {
        }
        return true;
    }

    public static final String SHIM =
            "(function(){if(window.kq&&window.kq.__v===10)return;var i=0,cb={};" +
                    "window.__kqCb=function(id,ok,data){var f=cb[id];if(!f)return;delete cb[id];" +
                    "if(ok){var v=data;try{v=JSON.parse(data)}catch(e){};f[0](v)}else{var d=data;try{d=JSON.parse(data)}catch(e){};var e=new Error((d&&d.err)||'调用失败');e.data=d;f[1](e)}};" +
                    "function call(m,p){return new Promise(function(res,rej){var id=String(++i);cb[id]=[res,rej];try{window." + NAME + ".invoke(m,JSON.stringify(p||{}),id)}catch(e){delete cb[id];rej(e)}})}" +
                    "var api=function(m,p){return call(m,p)};api.__v=10;" +
                    "api.call=function(m,p){return call(String(m),p||{})};" +
                    "api.storage=function(){return call('store.usage')};" +
                    "api.log=function(l,t){return call('log.write',{level:String(l||'info'),text:String(t)})};" +
                    "api.logs=function(o){o=o||{};return call('log.tail',{limit:o.limit||100,level:o.level||'info',q:o.q||''})};" +
                    "api.toast=function(t){return call('ui.toast',{text:String(t)})};" +
                    "api.notify=function(t,x){return call('ui.notify',{title:String(t||''),text:String(x||'')})};" +
                    "api.vibrate=function(ms){return call('ui.vibrate',{ms:ms||30})};" +
                    "api.clip=function(t){return t===undefined?call('ui.clip.get'):call('ui.clip.set',{text:String(t)})};" +
                    "api.info=function(){return call('app.info')};" +
                    "api.sys=function(){return call('sys.info')};" +
                    "api.env=function(){return call('sys.env')};" +
                    "api.setting=function(t){return call('sys.open',{target:t})};" +
                    "api.list=function(p,s){return call('file.list',{path:p||'',scope:s||'app'})};" +
                    "api.read=function(p,s){return call('file.read',{path:p,scope:s||'app'})};" +
                    "api.apis=function(){return call('sys.apis')};" +
                    "api.size=function(p,s){return call('file.read',{path:p,scope:s||'app',meta:true})};" +
                    "api.quota=function(p,s){return call('file.size',{path:p||'',scope:s||'app'})};" +
                    "api.chunk=function(p,o,l,s){return call('file.read',{path:p,scope:s||'app',offset:o||0,length:l||0})};" +
                    "api.write=function(p,d,s){return call('file.write',{path:p,data:d,scope:s||'app'})};" +
                    "api.kvGet=function(k){return call('kv.get',{key:String(k)})};" +
                    "api.kvSet=function(k,v){return call('kv.set',{key:String(k),value:v===undefined||v===null?'':(typeof v==='string'?v:JSON.stringify(v))})};" +
                    "api.kvDel=function(k){return call('kv.del',{key:String(k)})};" +
                    "api.kvKeys=function(){return call('kv.keys')};" +
                    "api.kvAll=function(){return call('kv.all')};" +
                    "api.kvClear=function(){return call('kv.clear')};" +
                    "api.kvSize=function(){return call('kv.size')};" +
                    "api.rm=function(p,s){return call('file.delete',{path:p,scope:s||'app'})};" +
                    "api.http=function(u,o){o=o||{};o.url=u;return call('net.http',o)};" +
                    "api.socket=function(h,p,d){return call('net.socket',{host:h,port:p,data:d||''})};" +
                    "api.apps=function(f){return call('app.list',{filter:f||''})};" +
                    "api.exec=function(cmd,v){return call('shell.exec',{cmd:cmd,via:v||'auto'})};" +
                    "api.sha256=function(t){return call('hash.sha256',{text:t})};" +
                    "api.vpn=function(c){return call('vpn.open',c||{})};" +
                    "api.vpnClose=function(){return call('vpn.close',{})};" +
                    "api.shortcut=function(){return call('shortcut.add')};" +
                    "api.camera=function(){return call('camera.capture')};" +
                    "api.screen=function(b64){return call('screen.capture',{b64:!!b64})};" +
                    "api.a11y=function(){return call('a11y.status')};" +
                    "api.back=function(){return call('a11y.action',{what:'back'})};" +
                    "api.home=function(){return call('a11y.action',{what:'home'})};" +
                    "api.recents=function(){return call('a11y.action',{what:'recents'})};" +
                    "api.panel=function(){return call('a11y.action',{what:'notifications'})};" +
                    "api.click=function(t){return call('a11y.click',{text:String(t||'')})};" +
                    "api.input=function(t){return call('a11y.input',{text:String(t||'')})};" +
                    "api.ui=function(){return call('a11y.dump')};" +
                    "api.dev=function(m,p){return call('dev.'+m,p||{})};" +
                    "api.netState=function(){return call('dev.net_state')};" +
                    "api.wifi=function(o){return call('dev.wifi',o||{})};" +
                    "api.bt=function(){return call('dev.bt')};" +
                    "api.loc=function(){return call('dev.loc')};" +
                    "api.sensor=function(o){return call('dev.sensor',o||{})};" +
                    "api.accounts=function(){return call('dev.accounts')};" +
                    "api.calendar=function(o){return call('dev.calendar',o||{})};" +
                    "api.contacts=function(q){return call('dev.contacts',{q:q||''})};" +
                    "api.sms=function(o){return call('dev.sms',o||{})};" +
                    "api.dial=function(n,d){return call('dev.call',{to:String(n),direct:d!==false})};" +
                    "api.callLog=function(){return call('dev.calllog')};" +
                    "api.usage=function(ms){return call('dev.usage',{ms:ms||86400000})};" +
                    "api.wallpaper=function(p){return call('dev.wallpaper',{path:p,scope:'app'})};" +
                    "api.keepAwake=function(ms){return call('dev.awake',{ms:ms||600000})};" +
                    "api.alarm=function(at,text){return call('dev.alarm',{at:at,text:String(text||'')})};" +
                    "api.logcat=function(n){return call('dev.logcat',{lines:n||200})};" +
                    "api.putSetting=function(k,v){return call('dev.settings',{key:k,value:String(v)})};" +
                    "api.getSetting=function(k){return call('dev.settings_get',{key:k})};" +
                    "api.nfc=function(){return call('dev.nfc')};" +
                    "api.float=function(text,id){return call('dev.overlay',{action:'show',text:String(text||''),id:id||'default'})};" +
                    "api.floatClose=function(id){return call('dev.overlay',{action:'close',id:id||'default'})};" +
                    "api.lock=function(){return call('dev.lock')};" +
                    "api.screenInfo=function(){return call('dev.screen')};" +
                    "api.open=function(id,arg){return call('program.open',{id:id,arg:arg===undefined?'':String(arg)})};" +
                    "api.programs=function(){return call('program.list')};" +
                    "api.bg=function(id,action){return call('program.bg',{id:id||'',action:action||'state'})};" +
                    "api.running=function(){return call('runtime.state')};" +
                    "api.launchArg=function(){return window.__kqArg||''};" +
                    "api.args=function(){try{var s=window." + NAME + ".peek('args');if(s&&s.length>2)return JSON.parse(s)}catch(e){}return window.__kqArgs||{arg:window.__kqArg||'',data:'',from:'',at:0}};" +
                    "api.link=function(t,d,a){return call('program.link',{target:String(t||''),data:d===undefined?'':d,arg:a===undefined?'':String(a)})};" +
                    "api.linkable=function(){return call('program.linkable')};" +
                    "api.about=function(t){return call('program.info',{target:String(t||'')})};" +
                    "api.permLevels=function(){return call('perm.levels')};" +
                    "api.__err=function(m){return call('sys.erreport',{msg:String(m||'')})};" +
                    "window.addEventListener('error',function(e){try{api.__err('脚本错误 · '+(e.message||'')+' @'+(String(e.filename||'').replace('https://kq.local/',''))+':'+(e.lineno||0))}catch(x){}});" +
                    "window.addEventListener('unhandledrejection',function(e){var r=e.reason;try{api.__err('未处理的异步异常 · '+((r&&r.message)||r||''))}catch(x){}});" +
                    "var __ce=console.error;console.error=function(){try{api.__err('console.error \u00b7 '+[].slice.call(arguments).join(' '))}catch(x){}return __ce.apply(console,arguments)};" +
                    "window.kq=api;" +
                    "window.Kq=api;" +
                    "})();";
}
