package com.tyxy.kuai.runtime;

import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.KqApp;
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
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                View v = null;
                try {
                    File dir = new File(spec.dir);
                    DexClassLoader cl = new DexClassLoader(new File(dir, "classes.dex").getAbsolutePath(), dir.getAbsolutePath(), null, getClassLoader());
                    Class<?> k = cl.loadClass(spec.entry);
                    final IKqProgram p = (IKqProgram) k.newInstance();
                    KqContext ctx = new KqContext(spec.id, spec.name, spec.dir, KqApp.app.installer.dataDir(spec.id).getAbsolutePath(), new KqContext.Caller() {
                        @Override
                        public String call(String api, String json) throws Exception {
                            Object r = new Api(NativeProgramActivity.this, spec.id).call(apiU(api), new org.json.JSONObject(json));
                            return r.toString();
                        }
                    });
                    v = p.onCreate(NativeProgramActivity.this, ctx);
                    prog = p;
                } catch (Throwable t) {
                    err = t.getClass().getSimpleName() + "：" + t.getMessage();
                }
                final View fv = v;
                final String fe = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (fe != null) {
                            box.addView(errView(fe));
                        } else if (fv != null) {
                            box.addView(fv, new FrameLayout.LayoutParams(-1, -1));
                        }
                    }
                });
            }
        }).start();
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
        if (prog != null) {
            try {
                prog.onDestroy();
            } catch (Throwable ignored) {
            }
        }
        super.onDestroy();
    }
}
