package com.tyxy.kq.browser;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.tyxy.kuai.sdk.IKqProgram;
import com.tyxy.kuai.sdk.KqContext;

public class BrowserPlugin implements IKqProgram {

    private WebView web;
    private EditText addr;
    private ProgressBar bar;

    @Override
    public View onCreate(Context c, final KqContext k) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.parseColor("#05070C"));

        LinearLayout tools = new LinearLayout(c);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));

        TextView back = pill(c, "‹");
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (web.canGoBack()) {
                    web.goBack();
                }
            }
        });
        tools.addView(back);

        addr = new EditText(c);
        addr.setSingleLine(true);
        addr.setTextSize(12.5f);
        addr.setTextColor(0xFFEAF2FA);
        addr.setHintTextColor(0xFF5C6A7E);
        addr.setHint("输入网址或搜索内容");
        addr.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        addr.setBackground(round(0x14FFFFFF, dp(c, 16)));
        addr.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        alp.leftMargin = dp(c, 8);
        alp.rightMargin = dp(c, 8);
        tools.addView(addr, alp);

        TextView go = pill(c, "前往");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(addr.getText().toString());
            }
        });
        tools.addView(go);
        col.addView(tools);

        FrameLayout box = new FrameLayout(c);
        web = new WebView(c);
        web.setBackgroundColor(0xFF05070C);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                addr.setText(url);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                bar.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
        });
        box.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bar = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 2));
        blp.gravity = Gravity.TOP;
        box.addView(bar, blp);
        col.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        String start = "https://www.bing.com";
        try {
            String d = k.data().trim();
            if (d.startsWith("http://") || d.startsWith("https://")) {
                start = d;
            } else {
                String a = k.arg().trim();
                if (a.startsWith("http://") || a.startsWith("https://")) {
                    start = a;
                }
            }
        } catch (Throwable ignored) {
        }
        web.loadUrl(start);
        if (start.length() > 0) {
            addr.setText(start);
        }
        return col;
    }

    private void open(String input) {
        String u = input.trim();
        if (u.length() == 0) {
            return;
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            if (u.contains(".") && !u.contains(" ")) {
                u = "https://" + u;
            } else {
                u = "https://www.bing.com/search?q=" + android.net.Uri.encode(u);
            }
        }
        web.loadUrl(u);
    }

    private TextView pill(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(12.5f);
        t.setTextColor(0xFF3BE3C2);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        t.setBackground(round(0x1F3BE3C2, dp(c, 14)));
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(1, 0x22FFFFFF);
        return d;
    }

    private int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onResume() {
        if (web != null) {
            web.onResume();
        }
    }

    @Override
    public void onPause() {
        if (web != null) {
            web.onPause();
        }
    }

    @Override
    public void onDestroy() {
        if (web != null) {
            web.destroy();
        }
    }
}
