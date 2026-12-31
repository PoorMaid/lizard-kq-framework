package com.tyxy.kuai;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.tyxy.kuai.data.Auth;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.runtime.NativeProgramActivity;
import com.tyxy.kuai.runtime.ProgramService;
import com.tyxy.kuai.runtime.WebProgramActivity;
import com.tyxy.kuai.ui.Lock;

public class ProgramRouterActivity extends Activity {

    private Spec spec;
    private String arg;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            String pkg = getIntent() == null ? null : getIntent().getStringExtra("pkg");
            if (pkg == null && getIntent() != null && getIntent().getData() != null) {
                String d = getIntent().getData().toString();
                if (d.startsWith("kqp://")) {
                    pkg = d.substring("kqp://".length());
                }
                int q = pkg == null ? -1 : pkg.indexOf('?');
                if (q >= 0) {
                    pkg = pkg.substring(0, q);
                }
            }
            spec = pkg == null ? null : KqApp.app.db.get(pkg);
            if (spec == null) {
                tip("快程序不存在或已卸载");
                finish();
                return;
            }
            if (!spec.enabled) {
                tip("「" + spec.name + "」已被停用，可在详情页的「运行管理」里启用");
                finish();
                return;
            }
            arg = getIntent().getStringExtra("arg");
            if (spec.ui && !Auth.ok(spec.id) && Auth.lockedFor(spec.id) > 0) {
                tip(Auth.lockText(Auth.lockedFor(spec.id)));
                finish();
                return;
            }
            if (spec.ui && !Auth.ok(spec.id) && Reg.hasAcc(spec.id)) {
                Lock.prompt(this, "登录「" + spec.name + "」", "该快程序需要账号和密码才能进入", true, new Lock.Check() {
                    @Override
                    public boolean ok(String user, String pw) {
                        boolean r = Reg.checkAcc(spec.id, user, pw);
                        if (r) {
                            Auth.pass(spec.id);
                        } else {
                            Auth.fail(spec.id);
                        }
                        return r;
                    }

                    @Override
                    public String hint() {
                        long lock = Auth.lockedFor(spec.id);
                        if (lock > 0) {
                            return Auth.lockText(lock);
                        }
                        int n = Auth.fails(spec.id);
                        return n > 0 ? "账号或密码不对，还可以试 " + (Auth.MAX_FAIL - n) + " 次" : "账号或密码不对，再试一次";
                    }
                }, new Lock.Ok() {
                    @Override
                    public void run() {
                        gatePw();
                    }
                }, new Runnable() {
                    @Override
                    public void run() {
                        finish();
                    }
                });
                return;
            }
            gatePw();
        } catch (Throwable t) {
            tip("打开失败：" + t.getMessage());
            finish();
        }
    }

    private void gatePw() {
        if (spec.ui && !Auth.ok(spec.id) && Reg.hasPw(spec.id)) {
            Lock.prompt(this, "进入「" + spec.name + "」", "这是该快程序的进入密码", false, new Lock.Check() {
                @Override
                public boolean ok(String user, String pw) {
                    boolean r = Reg.checkPw(spec.id, pw);
                    if (r) {
                        Auth.pass(spec.id);
                    } else {
                        Auth.fail(spec.id);
                    }
                    return r;
                }

                @Override
                public String hint() {
                    long lock = Auth.lockedFor(spec.id);
                    if (lock > 0) {
                        return Auth.lockText(lock);
                    }
                    int n = Auth.fails(spec.id);
                    return n > 0 ? "密码不对，还可以试 " + (Auth.MAX_FAIL - n) + " 次" : "密码不对，再试一次";
                }
            }, new Lock.Ok() {
                @Override
                public void run() {
                    open();
                }
            }, new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            });
            return;
        }
        open();
    }

    private void open() {
        try {
            if (spec.ui && (Reg.hasAcc(spec.id) || Reg.hasPw(spec.id))) {
                Auth.mark(spec.id);
            }
            KqApp.app.db.touch(spec.id, System.currentTimeMillis());
            if (!getIntent().getBooleanExtra("_kqLink", false)) {
                com.tyxy.kuai.runtime.KqArg.set(spec.id, arg == null ? "" : arg, "", "");
            }
            if (!spec.ui) {
                ProgramService.start(this, spec, "从入口启动");
                tip("「" + spec.name + "」没有界面，已转入后台运行");
                finish();
                return;
            }
            Intent i = new Intent(this, spec.type.equals("native") ? NativeProgramActivity.class : WebProgramActivity.class);
            i.putExtra("pkg", spec.id);
            i.putExtra("arg", arg == null ? "" : arg);
            startActivity(i);
        } catch (Throwable t) {
            tip("启动失败：" + t.getMessage());
        }
        finish();
    }

    private void tip(String m) {
        try {
            Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }
}
