package com.tyxy.kuai.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Lock {

    public interface Ok {
        void run();
    }

    public static void prompt(final Activity a, String title, String sub, final boolean withUser, final Check check, final Ok ok) {
        prompt(a, title, sub, withUser, check, ok, null);
    }

    public static void prompt(final Activity a, String title, String sub, final boolean withUser, final Check check, final Ok ok, final Runnable cancel) {
        if (a == null || a.isFinishing()) {
            return;
        }
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(a, 18), T.dp(a, 6), T.dp(a, 18), T.dp(a, 4));
        if (sub != null && sub.length() > 0) {
            TextView n = T.text(a, sub, 11, T.DIM, false);
            n.setPadding(0, 0, 0, T.dp(a, 10));
            col.addView(n);
        }
        final EditText user = withUser ? U.field(a, "账号") : null;
        if (user != null) {
            user.setInputType(InputType.TYPE_CLASS_TEXT);
            user.setBackground(GlassBg.soft().round(T.dp(a, 12)));
            col.addView(user, new LinearLayout.LayoutParams(-1, -2));
            col.addView(T.space(a, 8));
        }
        final EditText pw = U.field(a, withUser ? "密码" : "输入密码");
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pw.setBackground(GlassBg.soft().round(T.dp(a, 12)));
        col.addView(pw, new LinearLayout.LayoutParams(-1, -2));
        final TextView err = T.text(a, "", 10.5f, T.DANGER, false);
        err.setPadding(0, T.dp(a, 8), 0, 0);
        err.setVisibility(View.GONE);
        col.addView(err);
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(col)
                .setPositiveButton("进入", null)
                .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface x, int w) {
                        x.dismiss();
                        if (cancel != null) {
                            cancel.run();
                        }
                    }
                })
                .create();
        final AlertDialog dlg = d;
        d.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface x) {
                if (cancel != null) {
                    cancel.run();
                }
            }
        });
        d.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface x) {
                dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String u = user == null ? "" : user.getText().toString().trim();
                        String p = pw.getText().toString();
                        if (check == null || check.ok(u, p)) {
                            dlg.dismiss();
                            if (ok != null) {
                                ok.run();
                            }
                            return;
                        }
                        err.setText(check.hint());
                        err.setVisibility(View.VISIBLE);
                        pw.setText("");
                    }
                });
                try {
                    pw.requestFocus();
                } catch (Throwable ignored) {
                }
            }
        });
        dlg.show();
    }

    public interface Check {
        boolean ok(String user, String pw);

        String hint();
    }

}
