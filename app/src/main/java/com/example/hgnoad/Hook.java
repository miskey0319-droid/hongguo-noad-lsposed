package com.example.hgnoad;

import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

/**
 * 红果免费短剧 去广告 (com.phoenix.read)  by @miskey0319
 *
 * 思路：不碰广告 SDK，只把红果自家业务层的「广告决策 / 免广告权益」层做重定向。
 *  - adfree  伪造免广告权益（PrivilegeManager 等唯一实现）
 *  - midroll 短剧中插 / 贴片
 *  - splash  开屏
 *  - pause   暂停广告
 *  - banner  横幅
 *  - readflow阅读流（小说/漫画）
 *  - audio   听书贴片
 *  - topview 品牌 TopView / 首刷
 *  - hard    深度兜底（混淆判定器 isAvailableForShowCondition 等，随版本可能失效）
 *
 * 所有 hook 都 findClassIfExists + try/catch，类不存在就跳过，不影响启动。
 */
public class Hook implements IXposedHookLoadPackage {

    /** 目标：红果免费短剧 / 红果免费漫剧（同一套代码，类名一致） */
    static final String[] PKGS = {"com.phoenix.read", "com.kylin.read"};
    static String PKG = "com.phoenix.read";
    static final String MODULE = "com.example.hgnoad";
    static final String PREF = "hgnoad_prefs";

    /** 动作 */
    static final int F = 0;   // return false
    static final int T = 1;   // return true
    static final int N = 2;   // return null / null (void)

    /** {组, 类, 方法, 动作} */
    static final Object[][] RULES = {
        // ---------------- adfree 免广告权益 ----------------
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "hasNoAdFollAllScene", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "hasNoAdForShortSeries", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "hasNoAdPrivilege", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "hasNoAdReadConsumptionPrivilege", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "isForeverNoAd", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "isNoAd", T},
        {"adfree", "com.dragon.read.component.biz.impl.privilege.PrivilegeManager", "hasInspireBookPrivilege", T},
        {"adfree", "com.dragon.read.ad.exciting.video.inspire.impl.NovelRewardAdDependImpl", "hasNoAdFollAllScene", T},
        {"adfree", "com.dragon.read.ad.exciting.video.inspire.impl.NovelRewardAdDependImpl", "isNoAd", T},
        {"adfree", "com.dragon.read.component.NsAdDependImpl", "readerIsAdFree", T},
        {"adfree", "com.dragon.read.component.NsAdDependImpl", "audioIsAdFree", T},
        {"adfree", "com.dragon.read.ad.util.AdUtil", "readerIsAdFree", T},

        // ---------------- midroll 短剧中插 / 贴片 ----------------
        {"midroll", "com.dragon.read.ad.onestop.story.controller.StoryAdController", "insertStoryAdView", F},
        {"midroll", "com.dragon.read.ad.onestop.story.controller.StoryAdController", "tryTriggerStoryAdInsert", N},
        {"midroll", "com.dragon.read.ad.onestop.story.controller.StoryAdController", "isStoryAdShown", F},
        {"midroll", "com.dragon.read.ad.onestop.story.controller.StoryAdController", "canInsertInCurrentScene", F},
        {"midroll", "com.dragon.read.ad.onestop.motioncomicpatch.impl.MotionComicPatchAdImpl", "canShowMotionComicPatchAd", F},
        {"midroll", "com.dragon.read.ad.onestop.motioncomicpatch.impl.MotionComicPatchAdImpl", "enableMotionComicPatchAd", F},
        {"midroll", "com.dragon.read.ad.onestop.impl.PatchExperimentImpl", "enableMusicPatchAd", F},
        {"midroll", "com.dragon.read.ad.onestop.impl.PatchExperimentImpl", "enablePatchAdShowOpt", F},
        {"midroll", "com.dragon.read.ad.onestop.impl.PatchExperimentImpl", "enablePatchAdUseAiStrategy", F},
        {"midroll", "com.dragon.read.nonstandard.ad.impl.NonStandardAdApiImpl", "isSeriesPatchAdAvailable", F},
        {"midroll", "com.dragon.read.nonstandard.ad.impl.NonStandardAdApiImpl", "hasSeriesPatchAd", F},
        {"midroll", "com.dragon.read.component.biz.impl.NsAdImpl", "enableSdkPatchAd", F},
        {"midroll", "com.dragon.read.component.biz.impl.NsAdImpl", "enableSeriesFeedTopViewAd", F},
        {"midroll", "com.dragon.read.ad.dynamicrequest.facade.ReadFlowAdDynamicInsertFacade", "isExistValidAd", F},

        // ---------------- splash 开屏 ----------------
        {"splash", "com.dragon.read.ad.openingscreenad.OpeningScreenADActivity", "showImcSplashView", N},
        {"splash", "com.dragon.read.ad.openingscreenad.OpeningScreenADActivity", "showBrandAdView", N},
        {"splash", "com.dragon.read.ad.openingscreenad.OpeningScreenADActivity", "showNaturalAdView", N},
        {"splash", "com.dragon.read.pages.splash.SplashActivity", "showAd", N},
        {"splash", "com.dragon.read.component.NsMineDependImpl", "canOpenSplashShake", F},
        {"splash", "com.dragon.read.component.biz.impl.NsAdImpl", "isSplashConfigEmpty", T},

        // ---------------- pause 暂停广告 ----------------
        {"pause", "com.dragon.read.ad.onestop.seriespause.impl.SeriesPauseAdImpl", "canShowPauseAd", F},
        {"pause", "com.dragon.read.ad.onestop.seriespause.impl.SeriesPauseAdImpl", "enablePauseAd", F},
        {"pause", "com.dragon.read.ad.onestop.seriespause.impl.SeriesPauseAdImpl", "requestAd", N},

        // ---------------- banner 横幅 ----------------
        {"banner", "com.dragon.read.ad.banner.manager.BannerAdConfigUtil", "canRequestBanner", F},
        {"banner", "com.dragon.read.ad.banner.manager.BannerAdConfigUtil", "enableBanner", F},
        {"banner", "com.dragon.read.ad.onestop.seriesbanner.config.SeriesBannerAdConfig", "enableBanner", F},
        {"banner", "com.dragon.read.ad.onestop.seriesbanner.impl.BannerDependImpl", "canRequestSeriesBanner", F},
        {"banner", "com.dragon.read.ad.onestop.seriesbanner.impl.BannerDependImpl", "requestBannerAd", N},
        {"banner", "com.dragon.read.ad.onestop.readerbanner.ReaderBannerOneStopHelper", "checkCanShowBanner", F},
        {"banner", "com.dragon.read.ad.banner.manager.ReaderBannerRequestManager", "checkBannerAdAvailable", F},
        {"banner", "com.dragon.read.ad.banner.manager.ReaderBannerRequestManager", "requestBannerIfNeed", N},
        {"banner", "com.dragon.read.ad.banner.manager.ReaderBannerDisplayStrategy", "checkCanShowBanner", F},
        {"banner", "com.dragon.read.component.biz.impl.NsAdImpl", "shouldSuppressReaderBanner", T},
        {"banner", "com.dragon.read.component.biz.impl.NsAdImpl", "isBannerNoAdView", T},
        {"banner", "com.dragon.read.component.biz.impl.NsAdImpl", "requestBannerIfNeed", N},

        // ---------------- readflow 阅读流（小说/漫画） ----------------
        {"readflow", "com.dragon.read.component.biz.impl.NsAdImpl", "needReadFlowAdLine", F},
        {"readflow", "com.dragon.read.ad.util.AdUtil", "readerIsAdFree", T},
        {"readflow", "com.dragon.read.component.NsComicAdDependImpl", "tryShowInspireAd", N},
        {"readflow", "com.dragon.read.component.NsCommunityDependImpl", "isHideFunctionInspireAd", T},

        // ---------------- audio 听书贴片 ----------------
        {"audio", "com.dragon.read.component.audio.impl.ui.ad.AudioAdManager", "checkPatchAdAvailable", F},
        {"audio", "com.dragon.read.component.audio.impl.ui.ad.AudioAdManager", "checkPatchAdEnable", F},
        {"audio", "com.dragon.read.component.audio.impl.ui.ad.AudioAdManager", "checkInfoFlowAdEnable", F},
        {"audio", "com.dragon.read.component.audio.impl.ui.ad.AudioAdManager", "canShowPatchAdInChapterChange", F},
        {"audio", "com.dragon.read.component.audio.impl.ui.ad.AudioAdManager", "isInShowPatchAdRange", F},
        {"audio", "com.dragon.read.component.biz.impl.NsAdImpl", "enableRequestAudioPatchAd", F},

        // ---------------- topview 品牌 TopView / 首刷 ----------------
        {"topview", "com.dragon.read.component.biz.impl.NsAdImpl", "checkCanShowTopViewInMainPage", F},
        {"topview", "com.dragon.read.component.biz.impl.NsAdImpl", "checkCanShowTopViewInReader", F},
        {"topview", "com.dragon.read.component.biz.impl.NsAdImpl", "isBrandTopViewShowing", F},
        {"topview", "com.dragon.read.component.NsUiDependImpl", "isBrandTopViewShowing", F},
        {"topview", "com.dragon.read.ad.onestop.comment.NsVideoCommentAdDependImpl", "isVideoCommentAdEnable", F},

        // ---------------- inspire 激励视频入口（默认关） ----------------
        {"inspire", "com.dragon.read.component.biz.impl.NsAdImpl", "isHideInspireAd", T},
        {"inspire", "com.dragon.read.reader.ad.experiment.ExperimentUtil", "isHideInspireAd", T},
        {"inspire", "com.dragon.read.reader.ad.experiment.ExperimentUtil", "enableShortStoryAd", F},

        // ---------------- hard 深度兜底（混淆判定器，跨版本可能变） ----------------
        {"hard", "d03.a", "a", F},          // 红果免费短剧 7.4.2.32 isAvailableForShowCondition -> 不可展示
        {"hard", "Qg6g6.Q9G6", "Q9G6", F},   // 红果免费漫剧 7.4.3.32 同上
    };

    private static final Map<String, Boolean> GROUP = new HashMap<String, Boolean>();
    private static final Set<String> HIT = new HashSet<String>();
    private static int hitCount = 0;

    @Override
    public void handleLoadPackage(LoadPackageParam lp) {
        boolean matched = false;
        for (String p : PKGS) if (p.equals(lp.packageName)) matched = true;
        if (!matched) return;
        PKG = lp.packageName;
        dumpApi();
        int ok = 0, miss = 0, fail = 0;
        for (Object[] r : RULES) {
            final String group = (String) r[0];
            if (!on(group)) continue;
            final String cls = (String) r[1];
            final String mth = (String) r[2];
            final int act = ((Integer) r[3]).intValue();
            try {
                Class<?> c = XposedHelpers.findClassIfExists(cls, lp.classLoader);
                if (c == null) { miss++; continue; }
                final String tag = cls.substring(cls.lastIndexOf('.') + 1) + "#" + mth;
                hookAll(c, mth, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam p) {
                        p.setResult(act == T ? Boolean.TRUE : (act == F ? Boolean.FALSE : null));
                        hit(tag);
                    }
                });
                ok++;
            } catch (Throwable t) {
                fail++;
                log("hook 失败 " + cls + "#" + mth + " -> " + t);
            }
        }
        log("v3.2 hook 生效 " + ok + " / 类缺失 " + miss + " / 失败 " + fail + " / 通道 " + HOOK_API);
    }


    // ===== LSPosed 2.1.0 的 legacy API 被重写进随机包名 dex，直接调
    // XposedHelpers.hookAllMethods 会 NoSuchMethodError。这里全部走反射 + 多层 fallback。 =====
    static String HOOK_API = "?";

    private static void dumpApi() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("XC_MethodHook=").append(XC_MethodHook.class.getName()).append("\n");
            sb.append("-- XposedHelpers --\n");
            for (java.lang.reflect.Method m : XposedHelpers.class.getMethods()) {
                if (!m.getDeclaringClass().getName().equals(XposedHelpers.class.getName())) continue;
                sb.append(sig(m)).append("\n");
            }
            sb.append("-- XposedBridge --\n");
            for (java.lang.reflect.Method m : XposedBridge.class.getMethods()) {
                if (!m.getDeclaringClass().getName().equals(XposedBridge.class.getName())) continue;
                sb.append(sig(m)).append("\n");
            }
            String out = sb.toString();
            log(out.length() > 6000 ? out.substring(0, 6000) : out);
        } catch (Throwable t) {
            log("dumpApi 失败 " + t);
        }
    }

    private static String sig(java.lang.reflect.Method m) {
        StringBuilder sb = new StringBuilder(m.getName()).append("(");
        Class<?>[] ps = m.getParameterTypes();
        for (int i = 0; i < ps.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(ps[i].getName());
        }
        return sb.append(")").toString();
    }

    private static void hookAll(Class<?> c, String name, XC_MethodHook cb) throws Throwable {
        Throwable err = null;
        // A) XposedHelpers.hookAllMethods
        for (java.lang.reflect.Method m : XposedHelpers.class.getMethods()) {
            if (!"hookAllMethods".equals(m.getName())) continue;
            Class<?>[] ps = m.getParameterTypes();
            if (ps.length != 3 || ps[0] != Class.class || ps[1] != String.class || !ps[2].isInstance(cb)) continue;
            try { m.invoke(null, c, name, cb); HOOK_API = "XposedHelpers.hookAllMethods"; return; }
            catch (Throwable t) { err = root(t); }
        }
        // B) XposedBridge.hookAllMethods
        for (java.lang.reflect.Method m : XposedBridge.class.getMethods()) {
            if (!"hookAllMethods".equals(m.getName())) continue;
            Class<?>[] ps = m.getParameterTypes();
            if (ps.length != 3 || ps[0] != Class.class || ps[1] != String.class || !ps[2].isInstance(cb)) continue;
            try { m.invoke(null, c, name, cb); HOOK_API = "XposedBridge.hookAllMethods"; return; }
            catch (Throwable t) { err = root(t); }
        }
        // C) XposedBridge.hookMethod(Member, XC_MethodHook) 逐个方法
        for (java.lang.reflect.Method hm : XposedBridge.class.getMethods()) {
            if (!"hookMethod".equals(hm.getName())) continue;
            Class<?>[] ps = hm.getParameterTypes();
            if (ps.length != 2 || !ps[0].isAssignableFrom(java.lang.reflect.Method.class) || !ps[1].isInstance(cb)) continue;
            int n = 0;
            for (java.lang.reflect.Method target : c.getDeclaredMethods()) {
                if (!target.getName().equals(name)) continue;
                hm.invoke(null, target, cb);
                n++;
            }
            if (n > 0) { HOOK_API = "XposedBridge.hookMethod"; return; }
            err = new NoSuchMethodException("没有名为 " + name + " 的方法");
        }
        throw err != null ? err : new NoSuchMethodException("找不到可用的 hook API");
    }

    private static Throwable root(Throwable t) {
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        return t;
    }

    private static boolean on(String key) {
        Boolean b = GROUP.get(key);
        if (b == null) {
            boolean v = true;
            if ("inspire".equals(key)) v = false;
            try {
                XSharedPreferences sp = new XSharedPreferences(MODULE, PREF);
                sp.reload();
                v = sp.getBoolean("enable_" + key, v);
            } catch (Throwable ignored) {
            }
            b = Boolean.valueOf(v);
            GROUP.put(key, b);
        }
        return b.booleanValue();
    }

    private static void hit(String tag) {
        synchronized (HIT) {
            if (hitCount > 400) return;
            if (HIT.add(tag)) {
                hitCount++;
                log("拦截命中 " + tag);
            }
        }
    }

    static void log(String s) {
        XposedBridge.log("[红果去广告] " + s);
        try {
            File dir = new File(Environment.getExternalStorageDirectory(),
                    "Android/data/" + PKG + "/files");
            if (!dir.exists()) dir.mkdirs();
            FileOutputStream fo = new FileOutputStream(new File(dir, "hgnoad.log"), true);
            fo.write(("[" + android.os.Process.myPid() + "] " + s + "\n").getBytes("UTF-8"));
            fo.close();
        } catch (Throwable ignored) {
        }
    }
}
