package com.personal.forwarder;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class SetupActivity extends Activity {
    private TextView s1, s2, s3, s4, s5, s6, s7;
    private EditText tokenField;
    private Button bSave, bDetect, bTest, bStart, bStop;
    private Switch swNotif, swSms;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String lastErr2 = "", lastErr3 = "", lastErr4 = "";
    private boolean busy3 = false, busy4 = false;

    private String[] perms() {
        List<String> l = new ArrayList<>();
        l.add(Manifest.permission.RECEIVE_SMS);
        l.add(Manifest.permission.READ_PHONE_STATE);
        l.add(Manifest.permission.READ_CALL_LOG);
        l.add(Manifest.permission.READ_CONTACTS);
        if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS);
        return l.toArray(new String[0]);
    }

    private boolean allGranted() {
        for (String p : perms()) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    private boolean batteryOk() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private boolean notifAccess() {
        String f = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return f != null && f.contains(getPackageName());
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private TextView title(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(17);
        v.setTextColor(Color.BLACK);
        v.setPadding(0, dp(18), 0, dp(4));
        v.setGravity(Gravity.START);
        return v;
    }

    private TextView status() {
        TextView v = new TextView(this);
        v.setTextSize(14);
        v.setGravity(Gravity.START);
        v.setPadding(0, dp(2), 0, dp(4));
        return v;
    }

    private TextView note(String t) { TextView v = status(); v.setText(t); return v; }

    private Button button(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setOnClickListener(l);
        return b;
    }

    private void appInfo() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.lang(this);
        boolean ar = T.ar();
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(12), dp(18), dp(30));
        root.setLayoutDirection(ar ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        sv.addView(root);
        setContentView(sv);

        Button lang = button(ar ? "English" : "العربية", new View.OnClickListener() {
            public void onClick(View v) {
                Store.setLang(SetupActivity.this, T.ar() ? "en" : "ar");
                recreate();
            }
        });
        root.addView(lang);

        TextView head = new TextView(this);
        head.setText(T.t("إعداد محوّل الرسائل والمكالمات إلى تيليغرام", "Telegram Forwarder Setup"));
        head.setTextSize(20);
        head.setTextColor(Color.BLACK);
        head.setGravity(Gravity.START);
        root.addView(head);

        root.addView(title(T.t("١) الصلاحيات", "1) Permissions")));
        root.addView(note(T.t("سيطلب التطبيق الآن كل الصلاحيات دفعة واحدة: استقبال الرسائل، حالة الهاتف، سجل المكالمات، جهات الاتصال، والإشعارات. اضغط \"السماح\" على كل واحدة.",
                "The app now asks for all permissions together: receive SMS, phone state, call log, contacts and notifications. Tap \"Allow\" on each.")));
        root.addView(button(T.t("طلب كل الصلاحيات", "Request all permissions"), new View.OnClickListener() {
            public void onClick(View v) { requestPermissions(perms(), 100); }
        }));
        root.addView(button(T.t("فتح إعدادات التطبيق (إذا الصلاحيات معطّلة)", "Open app settings (if permissions are disabled)"), new View.OnClickListener() {
            public void onClick(View v) { appInfo(); }
        }));
        s1 = status();
        root.addView(s1);

        swSms = new Switch(this);
        swSms.setText(T.t("إرسال نص رسائل SMS إلى تيليغرام", "Forward SMS text to Telegram"));
        swSms.setChecked(Store.smsBody(this));
        swSms.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton v, boolean on) {
                Store.p(SetupActivity.this).edit().putBoolean("sms_body", on).apply();
            }
        });
        root.addView(swSms);
        root.addView(note(T.t("\u26A0 محادثات بوت تيليغرام غير مشفّرة طرفاً لطرف، وقد تحوي الرسائل رموز تحقق. إذا أطفأت الخيار يصلك تنبيه بالمرسل والوقت فقط.",
                "\u26A0 Telegram bot chats are not end-to-end encrypted and SMS may contain verification codes. If you turn this off you get only an alert with sender and time.")));

        root.addView(title(T.t("٢) توكن البوت", "2) Bot token")));
        root.addView(note(T.t("أنشئ بوتاً من @BotFather في تيليغرام والصق التوكن هنا. يبقى التوكن على هذا الجهاز فقط.",
                "Create a bot with @BotFather in Telegram and paste the token here. The token stays on this device only.")));
        tokenField = new EditText(this);
        tokenField.setHint("123456789:AA...");
        tokenField.setSingleLine(true);
        tokenField.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        tokenField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        tokenField.setText(Store.token(this));
        root.addView(tokenField);
        bSave = button(T.t("حفظ التوكن", "Save token"), new View.OnClickListener() {
            public void onClick(View v) {
                String t = tokenField.getText().toString().trim();
                if (!t.matches("\\d{5,}:[A-Za-z0-9_-]{20,}")) {
                    lastErr2 = T.t("شكل التوكن غير صحيح. انسخه كاملاً من BotFather.", "Invalid token format. Copy it in full from BotFather.");
                    refresh();
                    return;
                }
                lastErr2 = "";
                if (!t.equals(Store.token(SetupActivity.this))) {
                    Store.p(SetupActivity.this).edit().putString("token", t).remove("chat").putBoolean("test_ok", false).apply();
                }
                refresh();
            }
        });
        root.addView(bSave);
        s2 = status();
        root.addView(s2);

        root.addView(title(T.t("٣) كشف رقم المحادثة", "3) Detect chat ID")));
        root.addView(note(T.t("افتح بوتك في تيليغرام وأرسل له أي رسالة (مثلاً: مرحبا)، ثم اضغط \"كشف\".",
                "Open your bot in Telegram, send it any message (e.g. hello), then tap \"Detect\".")));
        bDetect = button(T.t("كشف رقم المحادثة", "Detect chat ID"), new View.OnClickListener() {
            public void onClick(View v) { detect(); }
        });
        root.addView(bDetect);
        s3 = status();
        root.addView(s3);

        root.addView(title(T.t("٤) رسالة تجريبية", "4) Test message")));
        bTest = button(T.t("إرسال رسالة تجريبية", "Send test message"), new View.OnClickListener() {
            public void onClick(View v) { test(); }
        });
        root.addView(bTest);
        s4 = status();
        root.addView(s4);

        root.addView(title(T.t("٥) استثناء توفير البطارية", "5) Battery optimization exemption")));
        root.addView(note(T.t("ضروري حتى لا يوقف النظام التطبيق في الخلفية. على شاومي: اجعل البطارية \"No restrictions\" وفعّل Autostart وأقفل التطبيق في قائمة المهام الأخيرة.",
                "Required so the system does not stop the app in the background. On Xiaomi: set battery to \"No restrictions\", enable Autostart and lock the app in the recents screen.")));
        root.addView(button(T.t("السماح بالعمل دون قيود البطارية", "Allow running without battery limits"), new View.OnClickListener() {
            public void onClick(View v) { askBattery(); }
        }));
        s5 = status();
        root.addView(s5);

        root.addView(title(T.t("٥ب) تحويل الإشعارات (اختياري)", "5b) Notification forwarding (optional)")));
        root.addView(note(T.t("\u26A0 تنبيه: نصوص الإشعارات المختارة (قد تشمل رموز تحقق ومحادثات خاصة) تمر عبر بوت تيليغرام وهو غير مشفّر طرفاً لطرف. اختر فقط التطبيقات التي تقبل ذلك. في أندرويد ١٥ وما بعد قد يخفي النظام محتوى الإشعارات الحساسة عن التطبيقات.",
                "\u26A0 Warning: the text of the notifications you select (which may include verification codes and private chats) passes through a Telegram bot, which is not end-to-end encrypted. Select only apps you accept this for. On Android 15+ the system may hide sensitive notification content from apps.")));
        root.addView(button(T.t("منح صلاحية الوصول للإشعارات", "Grant notification access"), new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
                catch (Exception e) { appInfo(); }
            }
        }));
        root.addView(button(T.t("إذا كانت الصلاحية رمادية: الإعدادات المقيّدة", "If greyed out: restricted settings"), new View.OnClickListener() {
            public void onClick(View v) { appInfo(); }
        }));
        root.addView(button(T.t("اختيار التطبيقات", "Choose apps"), new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SetupActivity.this, AppPickerActivity.class)); }
        }));
        swNotif = new Switch(this);
        swNotif.setText(T.t("تفعيل تحويل الإشعارات", "Enable notification forwarding"));
        swNotif.setChecked(Store.notifOn(this));
        swNotif.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton v, boolean on) {
                Store.p(SetupActivity.this).edit().putBoolean("notif_on", on).apply();
                refresh();
            }
        });
        root.addView(swNotif);
        s7 = status();
        root.addView(s7);

        root.addView(title(T.t("٦) التشغيل", "6) Run")));
        bStart = button(T.t("تشغيل الخدمة", "Start service"), new View.OnClickListener() {
            public void onClick(View v) {
                Store.p(SetupActivity.this).edit().putBoolean("enabled", true).apply();
                ForwardService.start(SetupActivity.this);
                if (!batteryOk()) askBattery();
                refresh();
            }
        });
        root.addView(bStart);
        bStop = button(T.t("إيقاف الخدمة", "Stop service"), new View.OnClickListener() {
            public void onClick(View v) {
                Store.p(SetupActivity.this).edit().putBoolean("enabled", false).apply();
                ForwardService.stop(SetupActivity.this);
                refresh();
            }
        });
        root.addView(bStop);
        s6 = status();
        root.addView(s6);

        if (!allGranted() && firstRun()) requestPermissions(perms(), 100);
    }

    private boolean firstRun() {
        boolean first = !Store.p(this).getBoolean("asked", false);
        Store.p(this).edit().putBoolean("asked", true).apply();
        return first;
    }

    private void askBattery() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void detect() {
        final String token = Store.token(this);
        if (token.length() == 0) { lastErr3 = T.t("احفظ التوكن أولاً.", "Save the token first."); refresh(); return; }
        busy3 = true; lastErr3 = ""; refresh();
        new Thread(new Runnable() {
            public void run() {
                final String[] err = new String[1];
                final Telegram.ChatInfo ci = Telegram.detectChat(token, err);
                ui.post(new Runnable() {
                    public void run() {
                        busy3 = false;
                        if (ci == null) {
                            lastErr3 = err[0] != null ? err[0] : T.t("لم أجد رسالة. أرسل أي رسالة للبوت في تيليغرام ثم اضغط كشف مرة أخرى.", "No message found. Send any message to the bot in Telegram, then tap Detect again.");
                        } else {
                            Store.p(SetupActivity.this).edit().putString("chat", ci.chatId).putString("chat_name", ci.name).putBoolean("test_ok", false).apply();
                        }
                        refresh();
                    }
                });
            }
        }).start();
    }

    private void test() {
        if (!Store.configured(this)) { lastErr4 = T.t("أكمل الخطوتين ٢ و ٣ أولاً.", "Finish steps 2 and 3 first."); refresh(); return; }
        busy4 = true; lastErr4 = ""; refresh();
        final String token = Store.token(this), chat = Store.chat(this);
        new Thread(new Runnable() {
            public void run() {
                final Telegram.Result r = Telegram.sendMessage(token, chat, "\u2705 " + T.t("رسالة تجريبية من محوّل الرسائل. إذا وصلتك فالإعداد سليم.", "Test message from Telegram Forwarder. If you see this, setup works."));
                ui.post(new Runnable() {
                    public void run() {
                        busy4 = false;
                        Store.p(SetupActivity.this).edit().putBoolean("test_ok", r.ok).apply();
                        if (!r.ok) lastErr4 = T.t("فشل الإرسال: ", "Send failed: ") + r.error;
                        refresh();
                    }
                });
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] g) { refresh(); }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean perm = allGranted();
        boolean tok = Store.token(this).length() > 0;
        boolean chat = Store.chat(this).length() > 0;
        boolean test = Store.p(this).getBoolean("test_ok", false);
        boolean bat = batteryOk();
        boolean on = Store.enabled(this);
        String X = "\u274C ", OK = "\u2705 ", W = "\u26A0 ";

        s1.setText(perm ? OK + T.t("كل الصلاحيات ممنوحة", "All permissions granted")
                : W + T.t("ناقص بعض الصلاحيات. في أندرويد ١٣ وما بعد قد تكون صلاحيات الرسائل مقفلة للتطبيقات المثبّتة يدوياً: افتح إعدادات التطبيق ثم القائمة (⋮) ثم \"السماح بالإعدادات المقيّدة\"، ثم امنح الصلاحيات.",
                "Some permissions are missing. On Android 13+ SMS permissions can be locked for sideloaded apps: open app settings, tap the menu (⋮), choose \"Allow restricted settings\", then grant the permissions."));
        s1.setTextColor(perm ? Color.rgb(0, 120, 0) : Color.rgb(180, 90, 0));

        s2.setText(lastErr2.length() > 0 ? X + lastErr2 : tok ? OK + T.t("تم حفظ التوكن", "Token saved") : T.t("لم يُحفظ توكن بعد", "No token saved yet"));
        if (busy3) s3.setText(T.t("جارٍ البحث...", "Searching..."));
        else if (lastErr3.length() > 0) s3.setText(X + lastErr3);
        else if (chat) s3.setText(OK + T.t("تم الربط مع: ", "Linked to: ") + Store.p(this).getString("chat_name", "") + " (" + Store.chat(this) + ")");
        else s3.setText(T.t("لم يتم الكشف بعد", "Not detected yet"));
        if (busy4) s4.setText(T.t("جارٍ الإرسال...", "Sending..."));
        else if (lastErr4.length() > 0) s4.setText(X + lastErr4);
        else if (test) s4.setText(OK + T.t("أُرسلت الرسالة التجريبية. تأكد أنها وصلتك في تيليغرام.", "Test message sent. Check that it arrived in Telegram."));
        else s4.setText(T.t("لم تُرسل بعد", "Not sent yet"));
        s5.setText(bat ? OK + T.t("التطبيق مستثنى من توفير البطارية", "App is exempt from battery optimization") : W + T.t("غير مستثنى بعد", "Not exempt yet"));
        boolean acc = notifAccess();
        int n = Store.apps(this).size();
        s7.setText((acc ? OK + T.t("صلاحية الإشعارات ممنوحة", "Notification access granted") : W + T.t("صلاحية الإشعارات غير ممنوحة", "Notification access not granted"))
                + " | " + T.t("التطبيقات المختارة: ", "Selected apps: ") + n
                + " | " + T.t("التحويل: ", "Forwarding: ") + (Store.notifOn(this) ? T.t("مفعّل", "on") : T.t("متوقف", "off")));
        if (swNotif.isChecked() != Store.notifOn(this)) swNotif.setChecked(Store.notifOn(this));
        s6.setText(on ? OK + T.t("الخدمة تعمل", "Service running") : T.t("الخدمة متوقفة", "Service stopped"));

        bDetect.setEnabled(tok);
        bTest.setEnabled(tok && chat);
        bStart.setEnabled(perm && tok && chat && test && !on);
        bStop.setEnabled(on);
    }
}
