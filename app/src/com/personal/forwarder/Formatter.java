package com.personal.forwarder;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Pure text formatting for forwarded items, in the language chosen in the app. */
public class Formatter {
    static String time(long ms) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(ms));
    }

    /** SMS forward. With includeBody=false only an alert (sender and time) is produced. */
    public static String sms(String sender, String body, long ms, boolean includeBody) {
        String s = "\uD83D\uDCE9 " + (includeBody ? T.t("رسالة SMS جديدة", "New SMS") : T.t("وصلت رسالة جديدة (النص غير مُرسل)", "New SMS received (text not forwarded)"))
                + "\n" + T.t("من: ", "From: ") + sender
                + "\n" + T.t("الوقت: ", "Time: ") + time(ms);
        if (includeBody) return s + "\n\n" + body;
        return s + "\n" + T.t("افتح الرسالة على الهاتف نفسه.", "Open the message on the phone itself.");
    }

    public static String call(String kind, String number, String name, long ms) {
        String title;
        if ("ringing".equals(kind)) title = "\uD83D\uDCDE " + T.t("مكالمة واردة", "Incoming call");
        else if ("missed".equals(kind)) title = "\u274C " + T.t("مكالمة فائتة", "Missed call");
        else title = "\u2705 " + T.t("مكالمة تم الرد عليها", "Call answered");
        String who = (number == null || number.length() == 0) ? T.t("رقم مخفي أو غير معروف", "Hidden or unknown number") : number;
        String s = title + "\n" + T.t("الرقم: ", "Number: ") + who;
        if (name != null && name.length() > 0) s += "\n" + T.t("الاسم: ", "Name: ") + name;
        return s + "\n" + T.t("الوقت: ", "Time: ") + time(ms);
    }

    public static String notification(String app, String title, String text, long ms) {
        String s = "\uD83D\uDD14 " + T.t("إشعار من ", "Notification from ") + app;
        if (title != null && title.length() > 0) s += "\n" + title;
        if (text != null && text.length() > 0) s += "\n" + text;
        return s + "\n\n" + time(ms);
    }
}
