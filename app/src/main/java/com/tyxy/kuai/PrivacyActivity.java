package com.tyxy.kuai;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Lock;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.ArrayList;
import java.util.List;

public class PrivacyActivity extends KqAct {

    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("隐私中心", true));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 30));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        if (Reg.hasPpw() && !com.tyxy.kuai.data.Auth.ok(com.tyxy.kuai.data.Auth.PRIVACY)) {
            col.addView(T.text(this, "这一页需要隐私密码", 12, T.DIM, false));
            Lock.prompt(this, "隐私中心", "输入隐私密码后才能查看隐藏的程序", false, new Lock.Check() {
                @Override
                public boolean ok(String user, String pw) {
                    boolean r = Reg.checkPpw(pw);
                    if (r) {
                        com.tyxy.kuai.data.Auth.pass(com.tyxy.kuai.data.Auth.PRIVACY);
                    } else {
                        com.tyxy.kuai.data.Auth.fail(com.tyxy.kuai.data.Auth.PRIVACY);
                    }
                    return r;
                }

                @Override
                public String hint() {
                    long lk = com.tyxy.kuai.data.Auth.lockedFor(com.tyxy.kuai.data.Auth.PRIVACY);
                    if (lk > 0) {
                        return com.tyxy.kuai.data.Auth.lockText(lk);
                    }
                    int n = com.tyxy.kuai.data.Auth.fails(com.tyxy.kuai.data.Auth.PRIVACY);
                    return n > 0 ? "隐私密码不对，还可以试 " + (com.tyxy.kuai.data.Auth.MAX_FAIL - n) + " 次" : "隐私密码不对";
                }
            }, new Lock.Ok() {
                @Override
                public void run() {
                    com.tyxy.kuai.data.Auth.mark(com.tyxy.kuai.data.Auth.PRIVACY);
                    Reg.unlock();
                    build();
                }
            }, new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            });
            return;
        }
        if (Reg.hasPpw()) {
            Reg.unlock();
        }
        build();
    }

    private void build() {
        col.removeAllViews();
        col.addView(guardCard());
        col.addView(T.space(this, 12));
        col.addView(hiddenCard());
        col.addView(T.space(this, 12));
        col.addView(lockCard());
        col.addView(T.space(this, 12));
        col.addView(noteCard());
    }

    private View guardCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "隐私密码", 13.5f, T.TEXT, true));
        v.addView(T.text(this, Reg.hasPpw() ? "已开启：每次进入隐私中心都要输一次，进入后 5 分钟内免重复输入。" : "未开启：建议设置隐私密码，避免他人打开本应用后看到已隐藏的程序。", 10.5f, T.DIM, false));
        v.addView(T.space(this, 10));
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(U.button(this, Reg.hasPpw() ? "修改密码" : "设置密码", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                askPw();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        if (Reg.hasPpw()) {
            r.addView(T.space(this, 8));
            r.addView(U.button(this, "取消密码", false, T.WARN, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    Lock.prompt(PrivacyActivity.this, "取消隐私密码", "先验证当前的隐私密码", false, new Lock.Check() {
                        @Override
                        public boolean ok(String user, String pw) {
                            return Reg.checkPpw(pw);
                        }

                        @Override
                        public String hint() {
                            return "密码不对";
                        }
                    }, new Lock.Ok() {
                        @Override
                        public void run() {
                            Reg.setPpw("");
                            Reg.unlock();
                            build();
                            toast("已取消隐私密码");
                        }
                    });
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        v.addView(r);
        c.addView(v);
        return c;
    }

    private void askPw() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(this, 18), T.dp(this, 6), T.dp(this, 18), 0);
        final android.widget.EditText a = U.field(this, "新的隐私密码");
        a.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        a.setBackground(GlassBg.soft().round(T.dp(this, 12)));
        box.addView(a, new LinearLayout.LayoutParams(-1, -2));
        box.addView(T.space(this, 8));
        final android.widget.EditText b = U.field(this, "再输一次");
        b.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        b.setBackground(GlassBg.soft().round(T.dp(this, 12)));
        box.addView(b, new LinearLayout.LayoutParams(-1, -2));
        new android.app.AlertDialog.Builder(this)
                .setTitle("隐私密码")
                .setMessage("只保存在本机，加盐哈希存储，连本应用也查不出原文；忘了只能清应用数据重置。")
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String p = a.getText() == null ? "" : a.getText().toString();
                        String q = b.getText() == null ? "" : b.getText().toString();
                        if (p.length() < 4) {
                            toast("至少 4 位，这次没保存");
                            return;
                        }
                        if (!p.equals(q)) {
                            toast("两次不一致，这次没保存");
                            return;
                        }
                        Reg.setPpw(p);
                        Reg.unlock();
                        build();
                        toast("隐私密码已保存");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private View hiddenCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "隐藏的程序", 13.5f, T.TEXT, true));
        List<Spec> hidden = new ArrayList<>();
        for (Spec s : KqApp.app.installer.list()) {
            if (Reg.hidden(s.id)) {
                hidden.add(s);
            }
        }
        if (hidden.isEmpty()) {
            v.addView(T.text(this, "没有隐藏的程序。在程序详情页的「运行管理」里可以把程序从列表隐藏，隐藏后只会出现在这里。", 10.5f, T.DIM, false));
        } else {
            v.addView(T.text(this, hidden.size() + " 个程序被隐藏，列表和搜索里都看不到。", 10.5f, T.DIM, false));
            for (Spec s : hidden) {
                v.addView(hiddenRow(s));
            }
        }
        c.addView(v);
        return c;
    }

    private View hiddenRow(final Spec s) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, T.dp(this, 10), 0, 0);
        r.addView(U.appIcon(this, s.iconPath(), s.name, 34));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 10);
        mid.addView(T.one(T.text(this, s.name, 12.5f, T.TEXT, true)));
        mid.addView(T.one(T.text(this, s.id, 10.2f, T.FAINT, false)));
        r.addView(mid, mlp);
        TextView open = U.button(this, "打开", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new Intent(PrivacyActivity.this, ProgramRouterActivity.class).putExtra("pkg", s.id));
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = T.dp(this, 6);
        r.addView(open, lp);
        TextView un = U.button(this, "取消隐藏", false, T.OK, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Reg.setHidden(s.id, false);
                build();
                toast("「" + s.name + "」已回到列表");
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-2, -2);
        lp2.leftMargin = T.dp(this, 6);
        r.addView(un, lp2);
        return r;
    }

    private View lockCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "加了锁的程序", 13.5f, T.TEXT, true));
        List<Spec> locked = new ArrayList<>();
        for (Spec s : KqApp.app.installer.list()) {
            if (Reg.hasPw(s.id) || Reg.hasAcc(s.id)) {
                locked.add(s);
            }
        }
        if (locked.isEmpty()) {
            v.addView(T.text(this, "还没有程序设过进入密码或账号。在程序详情页的「运行管理」里可以单独给某个程序加进入密码，或要求账号密码登录。", 10.5f, T.DIM, false));
        } else {
            v.addView(T.text(this, locked.size() + " 个程序启动前要验证。点「解除」会同时清掉它的进入密码和账号。", 10.5f, T.DIM, false));
            for (final Spec s : locked) {
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, T.dp(this, 10), 0, 0);
                r.addView(U.appIcon(this, s.iconPath(), s.name, 34));
                LinearLayout mid = new LinearLayout(this);
                mid.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
                mlp.leftMargin = T.dp(this, 10);
                mid.addView(T.one(T.text(this, s.name, 12.5f, T.TEXT, true)));
                String sub = Reg.hasAcc(s.id) ? "账号登录 · " + Reg.acc(s.id) : "进入密码";
                mid.addView(T.one(T.text(this, sub, 10, T.DIM, false)));
                r.addView(mid, mlp);
                TextView un = U.button(this, "解除", false, T.WARN, new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        Reg.clearAuth(s.id);
                        build();
                        toast("已解除「" + s.name + "」的验证");
                    }
                });
                r.addView(un);
                v.addView(r);
            }
        }
        v.addView(T.space(this, 10));
        v.addView(U.button(this, "立即锁上隐私中心", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Reg.lock();
                toast("已上锁，下次进入要输密码");
                finish();
            }
        }));
        c.addView(v);
        return c;
    }

    private View noteCard() {
        Card c = new Card(this, 20, 12);
        c.noPress();
        TextView t = T.text(this, "说明：这里的隐藏与密码都只作用在本框架内，程序文件本身没有被加密；防的是别人拿起手机随手打开，不防能拿到手机文件系统的人。", 10, T.FAINT, false);
        t.setLineSpacing(T.dp(this, 3), 1f);
        c.addView(t);
        return c;
    }

}
