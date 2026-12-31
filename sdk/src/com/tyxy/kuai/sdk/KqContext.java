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

    public JSONObject args() {
        try {
            return callJson("program.args", new JSONObject());
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    public String arg() {
        return args().optString("arg", "");
    }

    public String data() {
        return args().optString("data", "");
    }

    public String from() {
        return args().optString("from", "");
    }

    public JSONObject link(String target, String arg, Object data) throws Exception {
        JSONObject o = new JSONObject();
        o.put("target", target == null ? "" : target);
        o.put("arg", arg == null ? "" : arg);
        if (data != null) {
            o.put("data", data);
        }
        return callJson("program.link", o);
    }

    public JSONObject linkable() {
        try {
            return callJson("program.linkable", new JSONObject());
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    public JSONObject about(String target) {
        try {
            return callJson("program.info", new JSONObject().put("target", target == null ? "" : target));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }
}
