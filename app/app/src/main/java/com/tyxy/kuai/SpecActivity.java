package com.tyxy.kuai;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class SpecActivity extends KqAct {

    private TextView body;
    private TextView tab1;
    private TextView tab2;
    private ScrollView sv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("快程序规范", true));
        LinearLayout tabs = new LinearLayout(this);
        tabs.setPadding(T.dp(this, 16), 0, T.dp(this, 16), T.dp(this, 8));
        tab1 = tab("manifest 规范");
        tab2 = tab("打包与示例");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, T.dp(this, 40), 1f);
        lp.rightMargin = T.dp(this, 8);
        tabs.addView(tab1, lp);
        tabs.addView(tab2, new LinearLayout.LayoutParams(0, T.dp(this, 40), 1f));
        page.addView(tabs);
        sv = new ScrollView(this);
        body = U.mono(this, "", 10.5f, T.alpha(T.TEXT, 226));
        body.setPadding(T.dp(this, 16), T.dp(this, 6), T.dp(this, 16), navH + T.dp(this, 30));
        sv.addView(body, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        int t = getIntent().getIntExtra("tab", 0);
        load(t);
    }

    private TextView tab(String s) {
        TextView t = T.text(this, s, 12.5f, T.DIM, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 14)));
        t.setClickable(true);
        return t;
    }

    private void load(int tab) {
        try {
            loadInner(tab);
        } catch (Throwable t) {
            com.tyxy.kuai.KqApp.crash(t, "规范页");
            toast("规范页渲染出错，已记录到崩溃记录");
            body.setText(MainActivity.trace(t));
        }
    }

    private void loadInner(int tab) {
        tab1.setTextColor(tab == 0 ? T.TEXT : T.DIM);
        tab2.setTextColor(tab == 1 ? T.TEXT : T.DIM);
        tab1.setBackground(tab == 0 ? com.tyxy.kuai.ui.GlassBg.accent(T.ACCENT).round(T.dp(this, 14)) : com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 14)));
        tab2.setBackground(tab == 1 ? com.tyxy.kuai.ui.GlassBg.accent(T.ACCENT).round(T.dp(this, 14)) : com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 14)));
        final int t = tab;
        tab1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(0);
            }
        });
        tab2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(1);
            }
        });
        String asset = tab == 0 ? "spec.md" : "dev.md";
        body.setText(read(asset));
        sv.scrollTo(0, 0);
    }

    private String read(String name) {
        try {
            InputStream in = getAssets().open(name);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable e) {
            return "读不到 " + name + "：" + e.getMessage();
        }
    }
}
