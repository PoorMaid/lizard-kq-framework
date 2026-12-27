package com.tyxy.kuai;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

public class PrivActivity extends KqAct {

    private LinearLayout col;
    private TextView out;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("特权通道", true));
        ScrollView sv = new ScrollView(this);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 30));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        build();
    }

    private void build() {
        col.removeAllViews();
        col.addView(card("Root", Priv.rootReady() ? "已获得 uid 0" : Priv.rootText(), Priv.rootReady(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("正在通过 su 申请…");
                Priv.requestRoot(new Priv.Cb() {
                    @Override
                    public void done(boolean ok, String msg) {
                        toast(msg);
                        build();
                    }
                });
            }
        }, "通过 su 以 root 身份执行任意命令；部分机型需要在超级用户管理器中允许本应用。"));
        col.addView(T.space(this, 10));
        col.addView(card("Shizuku / Shevery", Priv.szText(), Priv.szGranted(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Priv.requestShizuku(PrivActivity.this, new Priv.Cb() {
                    @Override
                    public void done(boolean ok, String msg) {
                        toast(msg);
                        build();
                    }
                });
            }
        }, "以 shell(uid 2000) 身份执行命令，无需 root，但需要一个正在运行的 Shizuku 服务。"));
        col.addView(T.space(this, 10));
        col.addView(card("Dhizuku", Priv.dzText(), Priv.dzGranted(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("正在向 Dhizuku 申请…");
                Priv.requestDhizuku(PrivActivity.this, new Priv.Cb() {
                    @Override
                    public void done(boolean ok, String msg) {
                        toast(msg);
                        build();
                    }
                });
            }
        }, "设备所有者通道：需要先把 Dhizuku 设为设备所有者，并在它的授权列表里放行本应用；可做静默装卸、设备策略等操作。"));
        col.addView(T.space(this, 10));
        col.addView(a11yCard());
        col.addView(T.space(this, 10));
        col.addView(testCard());
        col.addView(T.space(this, 10));
        col.addView(diagCard());
    }

    private View card(String title, String state, boolean ok, View.OnClickListener l, String note) {
        Card c = new Card(this, 24, 16);
        c.noPress();
        if (ok) {
            GlassBg g = GlassBg.accent(T.OK);
            g.round(T.dp(this, 24));
            c.setBackground(g);
            c.bg = g;
        }
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, title, 15, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(U.chip(this, ok ? "可用" : "不可用", ok ? T.OK : T.WARN));
        v.addView(h);
        TextView s = T.text(this, state, 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(s);
        TextView n = T.text(this, note, 10.5f, T.FAINT, false);
        n.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(n);
        v.addView(T.space(this, 10));
        v.addView(U.button(this, ok ? "重新检测" : "立即授权", !ok, T.ACCENT, l));
        c.addView(v);
        return c;
    }

    private View a11yCard() {
        boolean ok = com.tyxy.kuai.service.KqA11y.ready();
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, "无障碍通道", 15, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(U.chip(this, ok ? "已连接" : "未开启", ok ? T.OK : T.WARN));
        v.addView(h);
        TextView s = T.text(this, ok ? "系统已连上「快程序无障碍通道」，可按快程序放开点击、输入、返回等操作。" : "系统设置里还没有开启「快程序无障碍通道」，读屏与模拟点击都用不了。", 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(s);
        TextView n = T.text(this, "入口：设置 → 无障碍 → 已下载的服务 → 快程序无障碍通道。开启后回来自动识别。", 10.5f, T.FAINT, false);
        n.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(n);
        v.addView(T.space(this, 10));
        v.addView(U.button(this, ok ? "去系统页面检查" : "去开启无障碍", !ok, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    toast("请在列表里找到「快程序无障碍通道」并开启");
                } catch (Throwable t) {
                    toast("打不开无障碍设置：" + t.getMessage());
                }
            }
        }));
        c.addView(v);
        return c;
    }

    private View testCard() {
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "通道自检", 15, T.TEXT, true));
        TextView note = T.text(this, "分别以 root / shizuku / 应用身份执行 id，确认哪条通道真能起进程。", 10.5f, T.FAINT, false);
        note.setPadding(0, T.dp(this, 6), 0, T.dp(this, 10));
        v.addView(note);
        final EditText ed = new EditText(this);
        ed.setText("id");
        ed.setTextSize(12);
        ed.setTextColor(T.TEXT);
        ed.setInputType(InputType.TYPE_CLASS_TEXT);
        ed.setBackground(GlassBg.soft().round(T.dp(this, 12)));
        ed.setPadding(T.dp(this, 12), T.dp(this, 8), T.dp(this, 12), T.dp(this, 8));
        v.addView(ed);
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "执行", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                run(ed.getText().toString());
            }
        }));
        out = U.mono(this, "等待执行…", 10.5f, T.DIM);
        out.setPadding(0, T.dp(this, 10), 0, 0);
        v.addView(out);
        c.addView(v);
        return c;
    }

    private void run(final String cmd) {
        out.setText("执行中…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final StringBuilder b = new StringBuilder();
                String[] vias = {"root", "shizuku", "dhizuku", "app"};
                for (String v : vias) {
                    Priv.R r = Priv.exec(cmd, v, 12000);
                    b.append("[").append(v).append("] code=").append(r.code).append(" via=").append(r.via).append('\n');
                    if (r.out.trim().length() > 0) {
                        b.append(r.out.trim()).append('\n');
                    }
                    if (r.err.trim().length() > 0) {
                        b.append("err: ").append(r.err.trim()).append('\n');
                    }
                    b.append('\n');
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        out.setText(b.toString());
                    }
                });
            }
        }).start();
    }

    private View diagCard() {
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "诊断信息", 15, T.TEXT, true));
        TextView d = U.mono(this, Priv.diag(), 10, T.DIM);
        d.setPadding(0, T.dp(this, 8), 0, 0);
        v.addView(d);
        v.addView(T.space(this, 10));
        v.addView(U.button(this, "复制诊断信息", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("kq", Priv.diag()));
                toast("已复制");
            }
        }));
        c.addView(v);
        return c;
    }
}
