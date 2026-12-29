package com.tyxy.kq.demo;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.sdk.IKqProgram;
import com.tyxy.kuai.sdk.KqContext;

import org.json.JSONObject;

public class DemoProgram implements IKqProgram {

    private TextView out;
    private KqContext k;

    @Override
    public View onCreate(Context c, final KqContext k) throws Exception {
        this.k = k;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.parseColor("#05070C"));
        col.setPadding(dp(c, 20), dp(c, 32), dp(c, 20), dp(c, 20));

        TextView title = new TextView(c);
        title.setText("原生示例");
        title.setTextColor(0xFFEAF2FA);
        title.setTextSize(22);
        col.addView(title);

        TextView sub = new TextView(c);
        sub.setText("这是在 Java 里手写的界面，onCreate 在主线程，可以放心建 View");
        sub.setTextColor(0xFF8B9BB0);
        sub.setTextSize(12);
        sub.setPadding(0, dp(c, 6), 0, dp(c, 16));
        col.addView(sub);

        Button sys = new Button(c);
        sys.setText("读系统信息");
        sys.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject o = k.callJson("sys.info", new JSONObject());
                    out.setText("机型 " + o.optString("brand") + " " + o.optString("model")
                            + "\nAndroid " + o.optString("android")
                            + "\n核心 " + o.optInt("cores"));
                } catch (Exception e) {
                    out.setText("失败：" + e.getMessage());
                }
            }
        });
        col.addView(sys);

        Button cmd = new Button(c);
        cmd.setText("执行 id 命令");
        cmd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String v;
                        try {
                            v = k.exec("id");
                        } catch (Exception e) {
                            v = "失败：" + e.getMessage();
                        }
                        final String text = v;
                        out.post(new Runnable() {
                            @Override
                            public void run() {
                                out.setText("阻塞接口放子线程调用：\n" + text);
                            }
                        });
                    }
                }).start();
            }
        });
        col.addView(cmd);

        out = new TextView(c);
        out.setTextColor(0xFFC9D6E5);
        out.setTextSize(12);
        out.setPadding(0, dp(c, 18), 0, 0);
        out.setText("点上面的按钮试试");
        col.addView(out);

        return col;
    }

    private int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onResume() {
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onDestroy() {
    }
}
