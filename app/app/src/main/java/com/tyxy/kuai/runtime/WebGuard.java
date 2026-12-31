package com.tyxy.kuai.runtime;

import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

public final class WebGuard {

    public static final int REVIVE_LIMIT = 2;

    private WebGuard() {
    }

    public static void base(WebSettings s) {
        if (s == null) {
            return;
        }
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        if (Build.VERSION.SDK_INT >= 26) {
            s.setSafeBrowsingEnabled(false);
        }
    }

    public static void inject(WebView v, String pkg, String inject) {
        if (v == null) {
            return;
        }
        try {
            v.evaluateJavascript(Bridge.SHIM, null);
            v.evaluateJavascript("window.__kqArg=" + org.json.JSONObject.quote(KqArg.get(pkg)) + ";", null);
            if (inject != null && inject.trim().length() > 0) {
                v.evaluateJavascript(inject, null);
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean revive(Context c, String pkg, int used) {
        if (used >= REVIVE_LIMIT) {
            Logs.write(Logs.ERROR, Logs.S_WEB, pkg, "渲染进程重复崩溃 " + used + " 次，已停止自动恢复");
            return false;
        }
        Logs.write(Logs.WARN, Logs.S_WEB, pkg, "渲染进程崩溃，正在重建页面（第 " + (used + 1) + " 次）");
        return true;
    }

    public static WebView blank(Context c, boolean dark) {
        WebView w = new WebView(c);
        w.setBackgroundColor(dark ? 0xFF05070C : Color.WHITE);
        base(w.getSettings());
        return w;
    }

    public static View errorPage(Context c, String what, String detail, View.OnClickListener retry) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int p = T.dp(c, 22);
        box.setPadding(p, p, p, p);
        box.setBackgroundColor(0xFF05070C);
        TextView title = T.text(c, what, 15.5f, T.TEXT, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView sub = T.text(c, detail == null || detail.length() == 0 ? "页面没有加载成功，可以重试或返回列表。" : detail, 11.5f, T.DIM, false);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = T.dp(c, 8);
        box.addView(sub, slp);
        if (retry != null) {
            TextView b = U.button(c, "重新加载", true, T.ACCENT, retry);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(c, 132), T.dp(c, 40));
            blp.topMargin = T.dp(c, 16);
            box.addView(b, blp);
        }
        ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(-1, -1);
        box.setLayoutParams(lp);
        return box;
    }

    public static String describe(int code, String desc) {
        String s = desc == null || desc.length() == 0 ? "网络或页面不可用" : desc;
        switch (code) {
            case android.webkit.WebViewClient.ERROR_HOST_LOOKUP:
                return "域名解析失败（" + s + "）";
            case android.webkit.WebViewClient.ERROR_CONNECT:
                return "无法连接服务器（" + s + "）";
            case android.webkit.WebViewClient.ERROR_TIMEOUT:
                return "连接超时（" + s + "）";
            case android.webkit.WebViewClient.ERROR_FILE_NOT_FOUND:
                return "页面文件不存在（" + s + "）";
            case android.webkit.WebViewClient.ERROR_UNSUPPORTED_SCHEME:
                return "不支持的地址协议（" + s + "）";
            case android.webkit.WebViewClient.ERROR_FAILED_SSL_HANDSHAKE:
                return "安全连接建立失败（" + s + "）";
            default:
                return s;
        }
    }
}
