package com.tyxy.kuai.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

public class KqA11y extends AccessibilityService {

    private static volatile KqA11y inst;

    public static boolean ready() {
        return inst != null;
    }

    public static KqA11y get() {
        return inst;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        inst = this;
        try {
            AccessibilityServiceInfo i = getServiceInfo();
            if (i != null) {
                i.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                        | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                        | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
                i.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
                i.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
                i.notificationTimeout = 60;
                setServiceInfo(i);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        inst = null;
        super.onDestroy();
    }

    public static boolean global(int action) {
        KqA11y s = inst;
        if (s == null) {
            return false;
        }
        try {
            return s.performGlobalAction(action);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean clickText(String text) {
        AccessibilityNodeInfo root = root();
        if (root == null || text == null || text.length() == 0) {
            return false;
        }
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        for (AccessibilityNodeInfo n : all) {
            CharSequence t = n.getText();
            CharSequence d = n.getContentDescription();
            if (t != null && t.toString().contains(text) || d != null && d.toString().contains(text)) {
                AccessibilityNodeInfo cur = n;
                for (int i = 0; i < 5 && cur != null; i++) {
                    if (cur.isClickable()) {
                        return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    }
                    cur = cur.getParent();
                }
            }
        }
        return false;
    }

    public static boolean setText(String text) {
        AccessibilityNodeInfo root = root();
        if (root == null) {
            return false;
        }
        AccessibilityNodeInfo focus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focus == null) {
            return false;
        }
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text == null ? "" : text);
        return focus.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    public static boolean clickAt(float x, float y) {
        return false;
    }

    public static boolean back() {
        return global(GLOBAL_ACTION_BACK);
    }

    public static String dump() {
        AccessibilityNodeInfo root = root();
        if (root == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        walk(root, b, 0);
        return b.toString();
    }

    private static AccessibilityNodeInfo root() {
        KqA11y s = inst;
        if (s == null) {
            return null;
        }
        try {
            return s.getRootInActiveWindow();
        } catch (Throwable t) {
            return null;
        }
    }

    private static void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out, int depth) {
        if (n == null || depth > 40 || out.size() > 900) {
            return;
        }
        out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = null;
            try {
                c = n.getChild(i);
            } catch (Throwable ignored) {
            }
            if (c != null) {
                collect(c, out, depth + 1);
            }
        }
    }

    private static void walk(AccessibilityNodeInfo n, StringBuilder b, int depth) {
        if (n == null || depth > 30 || b.length() > 12000) {
            return;
        }
        CharSequence t = n.getText();
        CharSequence d = n.getContentDescription();
        android.graphics.Rect r = new android.graphics.Rect();
        n.getBoundsInScreen(r);
        if (t != null && t.length() > 0 || d != null && d.length() > 0) {
            for (int i = 0; i < depth; i++) {
                b.append("  ");
            }
            b.append('[').append(r.left).append(',').append(r.top).append(',').append(r.right).append(',').append(r.bottom).append("] ");
            if (t != null) {
                b.append(t);
            }
            if (d != null && d.length() > 0) {
                b.append(" {").append(d).append('}');
            }
            if (n.isClickable()) {
                b.append(" (clickable)");
            }
            b.append('\n');
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = null;
            try {
                c = n.getChild(i);
            } catch (Throwable ignored) {
            }
            if (c != null) {
                walk(c, b, depth + 1);
            }
        }
    }
}
