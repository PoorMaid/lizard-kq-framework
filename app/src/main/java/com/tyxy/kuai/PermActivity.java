package com.tyxy.kuai;

import com.tyxy.kuai.perm.Snap;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Switch;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class PermActivity extends KqAct {

    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("权限矩阵", true));
        ScrollView sv = new ScrollView(this);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 30));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        Snap.one().watch(watcher);
        build();
        Snap.warm();
    }

    private final com.tyxy.kuai.core.Live.Watch watcher = new com.tyxy.kuai.core.Live.Watch() {
        @Override
        public void on() {
            if (Snap.one().busy()) {
                return;
            }
            build();
        }
    };

    @Override
    protected void onDestroy() {
        Snap.one().unwatch(watcher);
        super.onDestroy();
    }

    private void build() {
        try {
            buildInner();
        } catch (Throwable t) {
            com.tyxy.kuai.KqApp.crash(t, "权限中心");
            col.removeAllViews();
            col.addView(com.tyxy.kuai.ui.Err.card(this, t, new Runnable() {
                @Override
                public void run() {
                    build();
                }
            }));
        }
    }

    private void buildInner() {
        col.removeAllViews();
        List<Spec> apps = KqApp.app.installer.list();
        Card tip = new Card(this, 20, 14);
        tip.noPress();
        tip.addView(T.text(this, "每一行是一项权限，点开后可以给每个快程序单独开关。宿主未获得的权限会显示为不可用。", 11.5f, T.DIM, false));
        col.addView(tip);
        for (String g : Catalog.groups()) {
            TextView h = U.section(this, g);
            col.addView(h);
            Card c = new Card(this, 22, 4);
            c.noPress();
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            for (PermDef d : Catalog.group(g)) {
                v.addView(row(d, apps));
            }
            c.addView(v);
            col.addView(c);
        }
    }

    private View row(final PermDef d, final List<Spec> apps) {
        int on = 0;
        for (Spec s : apps) {
            if (KqApp.app.gate.app(s.id, d.key)) {
                on++;
            }
        }
        Boolean st = Snap.state(d.key);
        boolean host = st != null && st.booleanValue();
        boolean wait = st == null;
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(this, 12), T.dp(this, 11), T.dp(this, 12), T.dp(this, 11));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(T.one(T.text(this, d.name, 13.5f, T.TEXT, true)));
        TextView s = T.text(this, d.key + (wait ? " · 正在检测" : (host ? "" : " · 宿主未授权")), 10.2f, wait ? T.FAINT : (host ? T.FAINT : T.WARN), false);
        s.setPadding(0, T.dp(this, 2), 0, 0);
        mid.addView(s);
        h.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(U.chip(this, (wait ? "—" : String.valueOf(on)) + "/" + apps.size(), on > 0 ? T.ACCENT : T.FAINT));
        h.addView(T.text(this, "›", 17, T.FAINT, false));
        h.setClickable(true);
        h.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog(d, apps);
            }
        });
        return h;
    }

    private void dialog(PermDef d, List<Spec> apps) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(T.dp(this, 18), T.dp(this, 8), T.dp(this, 18), T.dp(this, 8));
        TextView head = T.text(this, d.desc + "\n" + d.key, 11.5f, T.DIM, false);
        v.addView(head);
        v.addView(T.space(this, 10));
        if (apps.isEmpty()) {
            v.addView(T.text(this, "还没有安装快程序", 12, T.FAINT, false));
        }
        for (final Spec s : apps) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, T.dp(this, 7), 0, T.dp(this, 7));
            row.addView(U.appIcon(this, s.iconPath(), s.name, 30));
            TextView n = T.text(this, s.name, 13, T.TEXT, false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
            nlp.leftMargin = T.dp(this, 10);
            row.addView(n, nlp);
            final Switch sw = new Switch(this);
            sw.on(KqApp.app.gate.app(s.id, d.key));
            sw.listen(new Switch.OnCheck() {
                @Override
                public void onCheck(boolean on) {
                    KqApp.app.gate.set(s.id, d.key, on);
                    build();
                }
            });
            row.addView(sw);
            v.addView(row);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(v);
        new android.app.AlertDialog.Builder(this)
                .setTitle(d.name)
                .setView(sv)
                .setPositiveButton("关闭", null)
                .show();
    }
}
