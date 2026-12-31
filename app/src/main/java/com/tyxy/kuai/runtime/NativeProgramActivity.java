package com.tyxy.kuai.runtime;

import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.sdk.IKqProgram;
import com.tyxy.kuai.sdk.KqContext;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;

import java.io.File;

import dalvik.system.DexClassLoader;

public class NativeProgramActivity extends KqAct {

    private Spec spec;
    private IKqProgram prog;
    private FrameLayout box;
    private boolean tracked;
    private boolean fg = true;

    @Override
    protected void onResume() {
        super.onResume();
        String pkg = getIntent().getStringExtra("pkg");
        if (pkg == null) {
            finish();
            return;
        }
        spec = KqApp.app.db.get(pkg);
        if (spec == null) {
            toast("快程序不存在");
            finish();
            return;
        }
        if (!spec.enabled) {
            toast("该快程序已被停用");
            finish();
            return;
        }
        if (!spec.ui) {
            toast("该快程序没有界面，请从入口以后台方式运行");
            finish();
            return;
        }
        if (!tracked) {
            tracked = true;
            Reg.open(spec.id);
        }
        if (box == null) {
            build();
        }
        if (prog != null) {
            try {
                prog.onResume();
            } catch (Throwable ignored) {
            }
        }
    }

    private void build() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(T.dp(this, 12), barH + T.dp(this, 8), T.dp(this, 12), T.dp(this, 8));
        TextView back = T.text(this, "←", 22, T.TEXT, false);
        back.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 36), T.dp(this, 36)));
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        TextView name = T.text(this, spec.name, 15.5f, T.TEXT, true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
        nlp.leftMargin = T.dp(this, 6);
        bar.addView(name, nlp);
        col.addView(bar);
        box = new FrameLayout(this);
        box.setBackgroundColor(Color.TRANSPARENT);
        box.setPadding(0, 0, 0, navH);
        col.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        page(col, false);
        run();
    }

    private void run() {
        com.tyxy.kuai.core.Task.io(new Runnable() {
            @Override
            public void run() {
                Class<?> loaded = null;
                String err = null;
                try {
                    File dir = new File(spec.dir);
                    DexClassLoader cl = new DexClassLoader(new File(dir, "classes.dex").getAbsolutePath(), dir.getAbsolutePath(), null, getClassLoader());
                    loaded = cl.loadClass(spec.entry);
                } catch (Throwable t) {
                    err = t.getClass().getSimpleName() + "：" + t.getMessage();
                }
                final Class<?> k = loaded;
                final String fe = err;
                com.tyxy.kuai.core.Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (fe != null || k == null) {
                            box.addView(errView(fe == null ? "入口类加载失败" : fe));
                            return;
                        }
                        try {
                            IKqProgram p = (IKqProgram) k.newInstance();
                            KqContext ctx = new KqContext(spec.id, spec.name, spec.dir, KqApp.app.installer.dataDir(spec.id).getAbsolutePath(), new KqContext.Caller() {
                                @Override
                                public String call(String api, String json) throws Exception {
                                    String a = api == null ? "" : api;
                                    if (com.tyxy.kuai.core.Task.main() && (a.indexOf("shell") >= 0 || a.indexOf("http") >= 0 || a.indexOf("socket") >= 0 || a.indexOf("vpn") >= 0)) {
                                        throw new Exception("主线程不能调用阻塞接口 " + a + "，请放到子线程里调用");
                                    }
                                    Object r = new Api(NativeProgramActivity.this, spec.id).call(apiU(api), new org.json.JSONObject(json));
                                    return r == null ? "" : r.toString();
                                }
                            });
                            View v = p.onCreate(NativeProgramActivity.this, ctx);
                            prog = p;
                            com.tyxy.kuai.data.Recover.ok(spec.id);
                            if (v == null) {
                                box.addView(errView("入口类 onCreate 返回了空视图"));
                            } else {
                                box.addView(v, new FrameLayout.LayoutParams(-1, -1));
                            }
                        } catch (Throwable t) {
                            KqApp.crash(t, "原生快程序 onCreate");
                            box.addView(errView(t.getClass().getSimpleName() + "：" + t.getMessage()));
                            int n = com.tyxy.kuai.data.Recover.fail(spec.id);
                            if (com.tyxy.kuai.data.Recover.shouldPrompt(spec.id, n)) {
                                com.tyxy.kuai.data.Recover.prompt(NativeProgramActivity.this, spec, new Runnable() {
                                    @Override
                                    public void run() {
                                        recreate();
                                    }
                                });
                            }
                        }
                    }
                });
            }
        });
    }

    private String apiU(String api) {
        return api;
    }

    private View errView(String e) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(T.dp(this, 20), T.dp(this, 40), T.dp(this, 20), 0);
        TextView t = T.text(this, "原生快程序启动失败", 17, T.DANGER, true);
        v.addView(t);
        TextView m = T.text(this, e + "\n\n请确认：classes.dex 存在、入口类实现了 IKqProgram、包由兼容 SDK 编译。", 12.5f, T.DIM, false);
        m.setPadding(0, T.dp(this, 10), 0, 0);
        v.addView(m);
        return v;
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        super.onActivityResult(code, res, data);
        Bridge.onResult(code, res, data);
    }

    @Override
    protected void onStart() {
        super.onStart();
        fg = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        fg = false;
        if (!tracked || spec == null) {
            return;
        }
        final String id = spec.id;
        int mode = Reg.bg(id);
        if (mode == Reg.BG_DENY) {
            com.tyxy.kuai.core.Task.ui(new Runnable() {
                @Override
                public void run() {
                    if (fg || isFinishing()) {
                        return;
                    }
                    Reg.close(id);
                    finish();
                }
            }, 800);
            return;
        }
        if (mode == Reg.BG_ALLOW) {
            return;
        }
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                if (fg || isFinishing()) {
                    return;
                }
                long d = Reg.close(id);
                Logs.write(Logs.INFO, Logs.S_SYS, id, "智能后台：5 分钟未回前台，已结束" + (d > 0 ? "，本次 " + Reg.dur(d) : ""));
                finish();
            }
        }, 300000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (prog != null) {
            try {
                prog.onPause();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (tracked && spec != null) {
            Reg.close(spec.id);
        }
        if (prog != null) {
            try {
                prog.onDestroy();
            } catch (Throwable ignored) {
            }
        }
        super.onDestroy();
    }
}
