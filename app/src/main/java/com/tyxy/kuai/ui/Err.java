package com.tyxy.kuai.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import com.tyxy.kuai.MainActivity;

public class Err {

    public static View card(Context c, Throwable t, final Runnable retry) {
        Card card = new Card(c, 20, 14);
        card.noPress();
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(c, "这一页没能画出来", 14.5f, T.DANGER, true));
        v.addView(T.space(c, 8));
        v.addView(U.mono(c, MainActivity.trace(t), 10.2f, T.FAINT));
        if (retry != null) {
            v.addView(T.space(c, 10));
            v.addView(U.button(c, "重试", true, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    retry.run();
                }
            }));
        }
        card.addView(v);
        return card;
    }
}
