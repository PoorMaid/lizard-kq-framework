package com.tyxy.kuai.sdk;

import org.json.JSONObject;

public final class KqContext {

    public final String appId;
    public final String appName;
    public final String appDir;
    public final String dataDir;
    private final Caller caller;

    public interface Caller {
        String call(String api, String json) throws Exception;
    }

    public KqContext(String appId, String appName, String appDir, String dataDir, Caller c) {
        this.appId = appId;
        this.appName = appName;
        this.appDir = appDir;
        this.dataDir = dataDir;
        this.caller = c;
    }

    public String call(String api, String json) throws Exception {
        return caller.call(api, json == null ? "{}" : json);
    }

    public JSONObject callJson(String api, JSONObject o) throws Exception {
        return new JSONObject(call(api, o == null ? "{}" : o.toString()));
    }

    public String exec(String cmd) throws Exception {
        return callJson("shell.exec", new JSONObject().put("cmd", cmd)).optString("out", "");
    }

    public String read(String path) throws Exception {
        return callJson("file.read", new JSONObject().put("path", path)).optString("text", "");
    }

    public void write(String path, String text) throws Exception {
        callJson("file.write", new JSONObject().put("path", path).put("data", text));
    }

    public void toast(String s) throws Exception {
        callJson("ui.toast", new JSONObject().put("text", s));
    }

    public JSONObject info() throws Exception {
        return callJson("app.info", new JSONObject());
    }
}
