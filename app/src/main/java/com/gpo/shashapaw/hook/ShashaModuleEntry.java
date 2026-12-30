// SPDX-License-Identifier: GPL-3.0-only
package com.gpo.shashapaw.hook;

import android.app.Notification;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.util.Log;
import android.widget.ImageView;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Method;

/**
 * Lightweight Vector / libxposed-102 entry for ShashaPaw.
 *
 * Scopes:
 * - `system` (`system_server`):
 *   Skips ColorOS OplusNotificationFixHelper.fixSmallIcon when `persist.shashapaw.mono_notif_icon=1`
 *   so apps keep their native Android monochrome smallIcon instead of colored launcher icons.
 *   Packages covered by {@link ChineseMonoIcons} get a built-in monochrome smallIcon instead.
 * - `com.android.systemui`:
 *   Hooks OplusNotificationIconStatusBarHelperImpl.oplusShouldShowIcon when
 *   `persist.shashapaw.hide_color_sb_icon=1`, hiding status-bar icons whose rendered smallIcon
 *   is still non-grayscale (colored), while keeping the notification intact in the shade.
 */
public final class ShashaModuleEntry extends XposedModule {
    private static final String PROP_MONO_ICON = "persist.shashapaw.mono_notif_icon";
    private static final String PROP_HIDE_COLOR_SB = "persist.shashapaw.hide_color_sb_icon";
    private static final String EXTRA_OPLUS_USE_APP_ICON = "oplus_smallicon_use_app_icon";
    private static final String PKG_SYSTEMUI = "com.android.systemui";

    private volatile boolean systemInstalled;
    private volatile boolean sysuiInstalled;
    private volatile Method sysPropGet;
    private volatile Method setSmallIcon;
    private volatile Method contrastGetInstance;
    private volatile Method contrastIsGrayscale;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        if (param.isSystemServer()) {
            installSystem(Thread.currentThread().getContextClassLoader());
        }
    }

    @Override
    public void onSystemServerStarting(SystemServerStartingParam param) {
        installSystem(param.getClassLoader());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (PKG_SYSTEMUI.equals(param.getPackageName()) && param.isFirstPackage()) {
            installSystemUi(param.getClassLoader());
        }
    }

    private synchronized void installSystem(ClassLoader cl) {
        if (systemInstalled || cl == null) return;
        try {
            cl.loadClass("com.android.server.SystemServer");
        } catch (Throwable ignored) {
            return;
        }
        systemInstalled = true;
        try {
            Class<?> helper = Class.forName(
                    "com.android.server.notification.OplusNotificationFixHelper",
                    false,
                    cl
            );
            // Deoptimize the caller so ART cannot inline private fixSmallIcon.
            for (Method m : helper.getDeclaredMethods()) {
                if ("fixNotificationForOplus".equals(m.getName())) {
                    try {
                        deoptimize(m);
                    } catch (Throwable ignored) {
                    }
                }
            }
            Method target = null;
            for (Method m : helper.getDeclaredMethods()) {
                if ("fixSmallIcon".equals(m.getName())) {
                    Class<?>[] params = m.getParameterTypes();
                    if (params.length >= 1 && params[0] == Notification.class) {
                        target = m;
                        break;
                    }
                }
            }
            if (target == null) {
                log(Log.WARN, null, "ShashaPaw: fixSmallIcon not found");
                return;
            }
            try {
                deoptimize(target);
            } catch (Throwable ignored) {
            }
            final boolean hasPkgArg = target.getParameterCount() >= 2
                    && target.getParameterTypes()[1] == String.class;
            if (!hasPkgArg) {
                log(Log.WARN, null, "ShashaPaw: fixSmallIcon has no package arg, built-in icons off");
            }
            hook(target)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        if ("1".equals(readProp(PROP_MONO_ICON))) {
                            if (hasPkgArg) {
                                Notification n = (Notification) chain.getArg(0);
                                String pkg = (String) chain.getArg(1);
                                applyBuiltInIcon(n, pkg);
                            }
                            return null;
                        }
                        return chain.proceed();
                    });
            log(Log.INFO, null, "ShashaPaw: monochrome notification icon hook ready");
        } catch (Throwable t) {
            log(Log.ERROR, null, "ShashaPaw: monochrome hook failed", t);
        }
    }

    /** Never throws: on failure the app's own smallIcon is kept, still skipping the ColorOS fix. */
    private void applyBuiltInIcon(Notification n, String pkg) {
        if (n == null || !ChineseMonoIcons.hasIcon(pkg)) return;
        try {
            Icon icon = ChineseMonoIcons.getIcon(pkg);
            if (icon == null) return;
            Method m = setSmallIcon;
            if (m == null) {
                // Notification.setSmallIcon(Icon) is @hide.
                m = Notification.class.getMethod("setSmallIcon", Icon.class);
                setSmallIcon = m;
            }
            m.invoke(n, icon);
            if (n.extras != null) n.extras.remove(EXTRA_OPLUS_USE_APP_ICON);
        } catch (Throwable t) {
            log(Log.WARN, null, "ShashaPaw: built-in icon failed for " + pkg, t);
        }
    }

    private synchronized void installSystemUi(ClassLoader cl) {
        if (sysuiInstalled || cl == null) return;
        sysuiInstalled = true;
        try {
            Class<?> helperCls = Class.forName(
                    "com.oplus.systemui.statusbar.notification.OplusNotificationIconStatusBarHelperImpl",
                    false,
                    cl
            );
            Method target = null;
            for (Method m : helperCls.getDeclaredMethods()) {
                if ("oplusShouldShowIcon".equals(m.getName()) && m.getParameterCount() == 1) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                log(Log.WARN, null, "ShashaPaw: oplusShouldShowIcon not found");
                return;
            }
            try {
                deoptimize(target);
            } catch (Throwable ignored) {
            }
            final ClassLoader sysuiCl = cl;
            hook(target)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object orig = chain.proceed();
                        if (!Boolean.TRUE.equals(orig)) return orig;
                        if (!"1".equals(readProp(PROP_HIDE_COLOR_SB))) return orig;
                        Object entry = chain.getArg(0);
                        if (entry != null && isColoredStatusBarIcon(entry, sysuiCl)) {
                            return Boolean.FALSE;
                        }
                        return orig;
                    });
            log(Log.INFO, null, "ShashaPaw: hide colored statusbar icon hook ready");
        } catch (Throwable t) {
            log(Log.ERROR, null, "ShashaPaw: sysui hook failed", t);
        }
    }

    private boolean isColoredStatusBarIcon(Object entry, ClassLoader cl) {
        try {
            Method getIcons = entry.getClass().getMethod("getIcons");
            Object iconPack = getIcons.invoke(entry);
            if (iconPack == null) return false;
            Method getSbIcon = iconPack.getClass().getMethod("getStatusBarIcon");
            Object iconView = getSbIcon.invoke(iconPack);
            if (!(iconView instanceof ImageView)) return false;
            ImageView iv = (ImageView) iconView;
            Drawable drawable = iv.getDrawable();
            if (drawable == null) return false;
            Context ctx = iv.getContext();
            if (ctx == null) return false;
            Object util = getContrastUtil(ctx, cl);
            if (util == null || contrastIsGrayscale == null) return false;
            Object isGray = contrastIsGrayscale.invoke(util, drawable);
            return Boolean.FALSE.equals(isGray);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Object getContrastUtil(Context ctx, ClassLoader cl) {
        try {
            if (contrastGetInstance == null || contrastIsGrayscale == null) {
                Class<?> utilCls;
                try {
                    utilCls = Class.forName("com.oplus.systemui.utils.OplusContrastColorUtil", false, cl);
                } catch (Throwable ignored) {
                    utilCls = Class.forName("com.android.internal.util.ContrastColorUtil", false, cl);
                }
                contrastGetInstance = utilCls.getMethod("getInstance", Context.class);
                contrastIsGrayscale = utilCls.getMethod("isGrayscaleIcon", Drawable.class);
            }
            return contrastGetInstance.invoke(null, ctx);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private String readProp(String key) {
        try {
            Method m = sysPropGet;
            if (m == null) {
                Class<?> sp = Class.forName("android.os.SystemProperties");
                m = sp.getMethod("get", String.class, String.class);
                sysPropGet = m;
            }
            Object v = m.invoke(null, key, "");
            return v == null ? "" : v.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
