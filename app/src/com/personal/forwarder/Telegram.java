package com.personal.forwarder;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

/** Minimal Telegram Bot API client. No Android dependencies so it can be tested on a plain JVM. */
public class Telegram {
    public static String BASE = "https://api.telegram.org";
    static final int MAX = 4000;

    public static class Result {
        public final boolean ok;
        public final String error;
        Result(boolean ok, String error) { this.ok = ok; this.error = error; }
    }

    public static class ChatInfo {
        public final String chatId;
        public final String name;
        ChatInfo(String chatId, String name) { this.chatId = chatId; this.name = name; }
    }

    static String request(String token, String method, String jsonBody) throws Exception {
        URL url = new URL(BASE + "/bot" + token + "/" + method);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        try {
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] data = (jsonBody == null ? "{}" : jsonBody).getBytes("UTF-8");
            OutputStream os = c.getOutputStream();
            os.write(data);
            os.close();
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (is != null) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
                is.close();
            }
            return bo.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    /** Sends text, splitting if longer than Telegram's limit. */
    public static Result sendMessage(String token, String chatId, String text) {
        try {
            int i = 0;
            if (text.length() == 0) text = " ";
            while (i < text.length()) {
                int end = Math.min(text.length(), i + MAX);
                String part = text.substring(i, end);
                JSONObject o = new JSONObject();
                o.put("chat_id", chatId);
                o.put("text", part);
                o.put("disable_web_page_preview", true);
                JSONObject r = new JSONObject(request(token, "sendMessage", o.toString()));
                if (!r.optBoolean("ok", false)) {
                    return new Result(false, r.optString("description", T.t("خطأ غير معروف", "Unknown error")));
                }
                i = end;
            }
            return new Result(true, null);
        } catch (Exception e) {
            return new Result(false, T.t("تعذر الاتصال: ", "Connection failed: ") + e.getClass().getSimpleName());
        }
    }

    /** Finds the most recent private chat that messaged the bot. Returns null if none. */
    public static ChatInfo detectChat(String token, String[] errOut) {
        try {
            JSONObject r = new JSONObject(request(token, "getUpdates", "{\"limit\":100,\"timeout\":0}"));
            if (!r.optBoolean("ok", false)) {
                errOut[0] = r.optString("description", T.t("خطأ غير معروف", "Unknown error"));
                return null;
            }
            JSONArray arr = r.optJSONArray("result");
            if (arr == null) return null;
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject u = arr.getJSONObject(i);
                JSONObject m = u.optJSONObject("message");
                if (m == null) continue;
                JSONObject chat = m.optJSONObject("chat");
                if (chat == null || !"private".equals(chat.optString("type"))) continue;
                String name = chat.optString("first_name", "");
                String last = chat.optString("last_name", "");
                if (last.length() > 0) name = name + " " + last;
                if (name.length() == 0) name = chat.optString("username", "");
                return new ChatInfo(String.valueOf(chat.getLong("id")), name);
            }
            return null;
        } catch (Exception e) {
            errOut[0] = T.t("تعذر الاتصال: ", "Connection failed: ") + e.getClass().getSimpleName();
            return null;
        }
    }
}
