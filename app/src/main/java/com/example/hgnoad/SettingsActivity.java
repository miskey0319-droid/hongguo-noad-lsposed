package com.example.hgnoad;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 设置页：按广告位分组开关。改完重开红果生效。 */
public class SettingsActivity extends Activity {

    private static final String PREF = "hgnoad_prefs";

    private static final String[][] ITEMS = {
        {"enable_adfree",   "① 伪造免广告权益（总闸·实验性）", "true"},
        {"enable_midroll",  "② 短剧中插 / 贴片广告",           "true"},
        {"enable_splash",   "③ 开屏广告",                     "true"},
        {"enable_pause",    "④ 暂停广告",                     "true"},
        {"enable_banner",   "⑤ 横幅 / 阅读器 banner",          "true"},
        {"enable_readflow", "⑥ 阅读流广告（小说/漫画）",        "true"},
        {"enable_audio",    "⑦ 听书贴片广告",                 "true"},
        {"enable_topview",  "⑧ 品牌 TopView / 首刷",           "true"},
        {"enable_inspire",  "⑨ 隐藏激励视频入口（看广告得金币）", "false"},
        {"enable_hard",     "⑩ 深度兜底（展示判定器，更强）",    "true"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final SharedPreferences sp = getSharedPreferences(PREF, MODE_PRIVATE);
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("红果去广告 · @miskey0319");
        title.setTextSize(20);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = new TextView(this);
        hint.setText("目标：红果免费短剧 com.phoenix.read\n     红果免费漫剧 com.kylin.read\n勾选 = 拦截该广告位。改完需重开红果。\n"
                + "①⑦⑩ 有失败风险，出问题先关掉这几项再试。");
        hint.setTextSize(12);
        hint.setPadding(0, (int) (6 * d), 0, (int) (10 * d));
        root.addView(hint);

        for (int i = 0; i < ITEMS.length; i++) {
            final String key = ITEMS[i][0];
            CheckBox cb = new CheckBox(this);
            cb.setText(ITEMS[i][1]);
            cb.setChecked(sp.getBoolean(key, Boolean.parseBoolean(ITEMS[i][2])));
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton button, boolean isChecked) {
                    Editor e = sp.edit();
                    e.putBoolean(key, isChecked);
                    e.apply();
                }
            });
            root.addView(cb);
        }

        TextView sign = new TextView(this);
        sign.setText("\n日志：/sdcard/Android/data/<红果包名>/files/hgnoad.log\n"
                + "—— by @miskey0319");
        sign.setTextSize(11);
        sign.setPadding(0, pad, 0, 0);
        root.addView(sign);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }
}
