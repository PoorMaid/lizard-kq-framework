package com.tyxy.kuai;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.runtime.NativeProgramActivity;
import com.tyxy.kuai.runtime.WebProgramActivity;

public class ProgramRouterActivity extends Activity {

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
            }
            Spec s = pkg == null ? null : KqApp.app.db.get(pkg);
            if (s == null) {
                android.widget.Toast.makeText(this, "快程序不存在或已卸载", android.widget.Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            if (!s.enabled) {
                android.widget.Toast.makeText(this, "该快程序已被停用", android.widget.Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            KqApp.app.db.touch(s.id, System.currentTimeMillis());
            String arg = getIntent().getStringExtra("arg");
            com.tyxy.kuai.runtime.KqArg.set(arg);
            Intent i = new Intent(this, s.type.equals("native") ? NativeProgramActivity.class : WebProgramActivity.class);
            i.putExtra("pkg", s.id);
            i.putExtra("arg", arg == null ? "" : arg);
            startActivity(i);
        } catch (Throwable ignored) {
        }
        finish();
    }
}
