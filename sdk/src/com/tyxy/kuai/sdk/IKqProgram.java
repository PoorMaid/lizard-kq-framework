package com.tyxy.kuai.sdk;

import android.content.Context;
import android.view.View;

public interface IKqProgram {
    View onCreate(Context c, KqContext k) throws Exception;

    void onResume();

    void onPause();

    void onDestroy();
}
