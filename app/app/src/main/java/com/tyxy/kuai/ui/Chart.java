package com.tyxy.kuai.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class Chart {

    private Chart() {
    }

    public static int[] colors() {
        return new int[]{T.ACCENT, T.ACCENT2, T.OK, T.WARN, 0xFF6FD3FF, 0xFFFF9AD5, 0xFFB7A0FF, 0xFF8CE0B0};
    }

    public static class Pie extends View {
        private final List<Float> vals = new ArrayList<>();

        public Pie(Context c) {
            super(c);
        }

        public void data(List<Float> values) {
            vals.clear();
            if (values != null) {
                vals.addAll(values);
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float w = getWidth();
            float h = getHeight();
            float r = Math.min(w, h) / 2f - T.dp(getContext(), 6);
            float cx = w / 2f;
            float cy = h / 2f;
            float sum = 0;
            for (Float f : vals) {
                sum += f == null ? 0 : f;
            }
            RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
            int[] cs = colors();
            if (sum <= 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(T.dp(getContext(), 14));
                p.setColor(0xFF1C2230);
                cv.drawArc(box, 0, 360, false, p);
            } else {
                float from = -90;
                for (int i = 0; i < vals.size(); i++) {
                    float v = vals.get(i);
                    float sweep = v * 360f / sum;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(T.dp(getContext(), 14));
                    p.setStrokeCap(sweep >= 360 ? Paint.Cap.BUTT : Paint.Cap.BUTT);
                    p.setColor(cs[i % cs.length]);
                    cv.drawArc(box, from + 1f, Math.max(0, sweep - 2f), false, p);
                    from += sweep;
                }
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(T.TEXT);
            p.setTextSize(T.dp(getContext(), 17));
            p.setTextAlign(Paint.Align.CENTER);
            String big = sum <= 0 ? "无数据" : "使用占比";
            cv.drawText(big, cx, cy - T.dp(getContext(), 2), p);
            p.setTextSize(T.dp(getContext(), 10));
            p.setColor(T.DIM);
            cv.drawText(sum <= 0 ? "还没有使用记录" : "合计 " + com.tyxy.kuai.data.Reg.dur((long) sum), cx, cy + T.dp(getContext(), 16), p);
        }
    }

    public static class Bars extends View {
        private final List<Float> vals = new ArrayList<>();
        private final List<String> labels = new ArrayList<>();

        public Bars(Context c) {
            super(c);
        }

        public void data(String[] ls, float[] vs) {
            vals.clear();
            labels.clear();
            if (ls != null) {
                for (String l : ls) {
                    labels.add(l);
                }
            }
            if (vs != null) {
                for (float v : vs) {
                    vals.add(v);
                }
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            int n = labels.size();
            if (n == 0) {
                return;
            }
            float w = getWidth();
            float h = getHeight();
            float pad = T.dp(getContext(), 8);
            float bottom = T.dp(getContext(), 18);
            float top = T.dp(getContext(), 14);
            float max = 0;
            for (Float f : vals) {
                max = Math.max(max, f == null ? 0 : f);
            }
            if (max <= 0) {
                p.setColor(T.FAINT);
                p.setTextSize(T.dp(getContext(), 10));
                p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("最近 7 天没有使用记录", w / 2, h / 2, p);
                return;
            }
            float slot = (w - pad * 2) / n;
            float bw = Math.min(slot * 0.5f, T.dp(getContext(), 22));
            p.setColor(0xFF202634);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(T.dp(getContext(), 9));
            float base = h - bottom;
            for (int i = 0; i < n; i++) {
                float v = i < vals.size() ? vals.get(i) : 0;
                float bh = (base - top) * v / max;
                float x = pad + slot * i + slot / 2f;
                p.setColor(0xFF202634);
                cv.drawRoundRect(new RectF(x - bw / 2f, top, x + bw / 2f, base), bw / 2f, bw / 2f, p);
                p.setColor(colors()[i % colors().length]);
                cv.drawRoundRect(new RectF(x - bw / 2f, base - bh, x + bw / 2f, base), bw / 2f, bw / 2f, p);
                p.setColor(T.FAINT);
                cv.drawText(labels.get(i), x, h - T.dp(getContext(), 4), p);
                p.setColor(T.FAINT);
                cv.drawText(v <= 0 ? "" : ((int) (v / 60000)) + "m", x, top - T.dp(getContext(), 3), p);
            }
        }
    }

    public static class Bar extends View {
        private float pct;
        private int color = Color.WHITE;

        public Bar(Context c) {
            super(c);
        }

        public void set(float p, int c) {
            pct = Math.max(0, Math.min(1, p));
            color = c;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float h = getHeight();
            float r = h / 2f;
            p.setColor(0xFF202634);
            cv.drawRoundRect(new RectF(0, 0, getWidth(), h), r, r, p);
            p.setColor(color);
            float w = getWidth() * pct;
            if (w > 0) {
                cv.drawRoundRect(new RectF(0, 0, Math.max(w, h), h), r, r, p);
            }
        }
    }
}
