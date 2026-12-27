// SPDX-License-Identifier: GPL-3.0-only
package com.gpo.shashapaw.hook;

import android.app.Notification;
import android.util.Log;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Method;

/**
 * Lightweight Vector / libxposed-102 entry for ShashaPaw.
 * Scope: system_server (android) only — does not overlap with Spectrum's hooks.
 *
 * Currently provides:
 * - Monochrome status-bar notification icons (`persist.shashapaw.mono_notif_icon=1`):
 *   skips ColorOS OplusNotificationFixHelper.fixSmallIcon so third-party apps keep their
 *   native Android monochrome smallIcon instead of being replaced with colored launcher icons.
 */
public final class ShashaModuleEntry extends XposedModule {
    private static final String PROP_MONO_ICON = "persist.shashapaw.mono_notif_icon";
    private volatile boolean installed;
    private volatile Method sysPropGet;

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

    private synchronized void installSystem(ClassLoader cl) {
        if (installed || cl == null) return;
        try {
            cl.loadClass("com.android.server.SystemServer");
        } catch (Throwable ignored) {
            return;
        }
        installed = true;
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
            hook(target)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        if ("1".equals(readProp(PROP_MONO_ICON))) {
                            return null;
                        }
                        return chain.proceed();
                    });
            log(Log.INFO, null, "ShashaPaw: monochrome notification icon hook ready");
        } catch (Throwable t) {
            log(Log.ERROR, null, "ShashaPaw: monochrome hook failed", t);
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
