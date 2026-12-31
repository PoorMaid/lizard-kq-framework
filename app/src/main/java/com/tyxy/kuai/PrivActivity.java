package com.tyxy.kuai;

import android.content.Intent;

import com.tyxy.kuai.core.Task;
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
        try {
            buildInner();
        } catch (Throwable t) {
            com.tyxy.kuai.KqApp.crash(t, "特权通道");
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
        col.addView(autoCard());
        col.addView(T.space(this, 10));
        boolean rOk = Priv.rootReady();
        col.addView(card("Root", rOk ? "已获得 uid 0" : Priv.rootText(), rOk, rOk ? "重新检测" : "用 Root 授权",
                new View.OnClickListener() {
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
                }, null, null,
                "通过 su 以 root 身份执行任意命令；部分机型需要在超级用户管理器中允许本应用。没有 su 就先用 Shizuku 或 Dhizuku。"));
        col.addView(T.space(this, 10));
        boolean sOk = Priv.szGranted();
        boolean sInst = Priv.szInstalled();
        col.addView(card("Shizuku / Shevery", Priv.szText(), sOk, sOk ? "重新检测" : (sInst ? "申请 Shizuku 授权" : "获取 Shizuku"),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!Priv.szInstalled()) {
                            link("https://github.com/RikkaApps/Shizuku/releases");
                            return;
                        }
                        Priv.requestShizuku(PrivActivity.this, new Priv.Cb() {
                            @Override
                            public void done(boolean ok, String msg) {
                                toast(msg);
                                build();
                            }
                        });
                    }
                }, sInst && !sOk ? "打开 Shizuku" : null, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!Priv.openShizuku()) {
                            toast("没打开 Shizuku，可能未安装");
                        }
                    }
                },
                "以 shell(uid 2000) 身份执行命令，不需要 root，但要在 Shizuku 里先启动服务并授权本应用。"));
        col.addView(T.space(this, 10));
        boolean dOk = Priv.dzGranted();
        boolean dInst = Priv.dzInstalled();
        col.addView(card("Dhizuku", Priv.dzText(), dOk, dOk ? "重新检测" : (dInst ? "申请 Dhizuku 授权" : "获取 Dhizuku"),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!Priv.dzInstalled()) {
                            link("https://github.com/iamr0s/Dhizuku/releases");
                            return;
                        }
                        toast("正在向 Dhizuku 申请，请在弹窗里允许…");
                        Priv.requestDhizuku(PrivActivity.this, new Priv.Cb() {
                            @Override
                            public void done(boolean ok, String msg) {
                                toast(msg);
                                build();
                            }
                        });
                    }
                }, dInst ? "打开 Dhizuku" : null, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!Priv.openDhizuku()) {
                            toast("没打开 Dhizuku，可能未安装");
                        }
                    }
                },
                "设备所有者通道：装好后要先把 Dhizuku 设为设备所有者，再回到这里申请；可做静默装卸、设备策略与改系统设置。"));
        col.addView(T.space(this, 10));
        col.addView(stepsCard());
        col.addView(T.space(this, 10));
        col.addView(a11yCard());
        col.addView(T.space(this, 10));
        col.addView(testCard());
        col.addView(T.space(this, 10));
        col.addView(diagCard());
    }

    private void link(String url) {
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Throwable t) {
            toast("没有可用浏览器");
        }
    }

    private View stepsCard() {
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "Dhizuku 怎么开通", 14, T.TEXT, true));
        String[] steps = {
                "1  安装 Dhizuku（使用上方「获取 Dhizuku」）",
                "2  将 Dhizuku 设为设备所有者：在 Dhizuku 内选择设置设备所有者；若无效，使用 Shizuku 或电脑 adb 执行 dpm set-device-owner com.rosan.dhizuku/.DhizukuDeviceAdminReceiver",
                "3  返回本页选择「申请 Dhizuku 授权」，在系统弹窗中允许",
                "4  在「权限中心」为目标程序开启 cap.pkg_priv（需要执行 shell 命令时再开启 cap.shell_shell）",
                "5  授予后，系统管理类程序即可修改设置、停用应用与管理权限"
        };
        for (String s : steps) {
            TextView t = T.text(this, s, 11, T.DIM, false);
            t.setPadding(0, T.dp(this, 5), 0, 0);
            v.addView(t);
        }
        v.addView(T.space(this, 10));
        LinearLayout dr = new LinearLayout(this);
        dr.setOrientation(LinearLayout.HORIZONTAL);
        dr.addView(U.button(this, "设备管理设置", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    startActivity(new android.content.Intent("android.settings.DEVICE_ADMIN_SETTINGS"));
                } catch (Throwable t) {
                    toast("打不开设备管理设置：" + t.getMessage());
                }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        dr.addView(T.space(this, 10));
        dr.addView(U.button(this, "Dhizuku 下载页", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                link("https://github.com/iamr0s/Dhizuku/releases");
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(dr);
        v.addView(T.space(this, 10));
        v.addView(U.button(this, "系统管理台在哪", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new android.content.Intent(PrivActivity.this, MainActivity.class));
            }
        }));
        c.addView(v);
        return c;
    }

    private View autoCard() {
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "自动补齐权限", 15, T.TEXT, true));
        int miss = com.tyxy.kuai.perm.AutoGrant.missCount(this);
        TextView s = T.text(this, com.tyxy.kuai.perm.PermApi.device() + " · 还缺 " + miss + " 项", 10.5f, miss == 0 ? T.OK : T.WARN, false);
        s.setPadding(0, T.dp(this, 5), 0, 0);
        v.addView(s);
        TextView tip = T.text(this, "按 Root → Shizuku → Dhizuku 顺序尝试，优先使用可用通道一次授予其余权限；需要系统弹窗确认的项目会单独列出。", 10.5f, T.DIM, false);
        tip.setPadding(0, T.dp(this, 5), 0, T.dp(this, 10));
        v.addView(tip);
        final TextView out = T.text(this, "", 10.5f, T.FAINT, false);
        v.addView(U.button(this, "开始自动补齐", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                out.setText("正在尝试，按通道顺序往下退…");
                com.tyxy.kuai.perm.AutoGrant.run(new com.tyxy.kuai.perm.AutoGrant.Cb() {
                    @Override
                    public void done(String report, int before, int after) {
                        out.setText("已从 " + before + " 项到 " + after + " 项\n" + report);
                        build();
                    }
                });
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        out.setPadding(0, T.dp(this, 8), 0, 0);
        v.addView(out);
        c.addView(v);
        return c;
    }

    private View card(String title, String state, boolean ok, String action, View.OnClickListener l, String action2, View.OnClickListener l2, String note) {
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
        v.addView(U.button(this, action, !ok, T.ACCENT, l));
        if (action2 != null && l2 != null) {
            v.addView(T.space(this, 8));
            v.addView(U.button(this, action2, false, T.ACCENT2, l2));
        }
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
        Task.io(new Runnable() {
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
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        out.setText(b.toString());
                    }
                });
            }
        });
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
