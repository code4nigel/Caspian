package com.caspian.betac.bridge;

import android.webkit.JavascriptInterface;

import com.caspian.betac.CaspianBridge;
import com.caspian.betac.prefs.FlowPreferences;
import com.caspian.betac.prefs.KeyValueStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Reflection and behavioral security suite verifying that:
 * 1. CaspianBridge has zero dependency on concrete MainActivity.
 * 2. 100% of @JavascriptInterface methods enforce BridgeSecurityPolicy and reject unauthorized callers.
 */
public class CaspianBridgeAuthTest {

    private FlowPreferences testPrefs;
    private AtomicInteger sensitivePortCalls;
    private String callerUrl;

    @Before
    public void setUp() {
        testPrefs = new FlowPreferences(new KeyValueStore.InMemoryKeyValueStore());
        sensitivePortCalls = new AtomicInteger(0);
        callerUrl = "https://evil.example.com/attack";
    }

    @After
    public void tearDown() {
        testPrefs.shutdown();
    }

    private BridgePorts createSpyPorts() {
        ClassLoader cl = BridgePorts.class.getClassLoader();
        BridgePorts.HostPort host = (BridgePorts.HostPort) Proxy.newProxyInstance(
                cl, new Class<?>[]{BridgePorts.HostPort.class}, (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getCallerUrl".equals(name)) {
                        return callerUrl;
                    }
                    sensitivePortCalls.incrementAndGet();
                    if ("getAppVersionName".equals(name)) return "1.3.56-BetaC";
                    if ("preferences".equals(name)) return testPrefs;
                    if ("runOnUiThread".equals(name) && args != null && args.length == 1 && args[0] instanceof Runnable) {
                        ((Runnable) args[0]).run();
                    }
                    return defaultReturnValue(method.getReturnType());
                });

        BridgePorts.SettingsPort settings = spyPort(BridgePorts.SettingsPort.class);
        BridgePorts.TabPort tabs = spyPort(BridgePorts.TabPort.class);
        BridgePorts.WaveguardPort waveguard = spyPort(BridgePorts.WaveguardPort.class);
        BridgePorts.MediaPort media = spyPort(BridgePorts.MediaPort.class);
        BridgePorts.ExportPort export = spyPort(BridgePorts.ExportPort.class);

        return new BridgePorts(host, settings, tabs, waveguard, media, export);
    }

    @SuppressWarnings("unchecked")
    private <T> T spyPort(Class<T> iface) {
        return (T) Proxy.newProxyInstance(
                iface.getClassLoader(),
                new Class<?>[]{iface},
                (proxy, method, args) -> {
                    sensitivePortCalls.incrementAndGet();
                    return defaultReturnValue(method.getReturnType());
                });
    }

    private static Object defaultReturnValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        if (type == String.class) return "";
        return null;
    }

    private static Object defaultArgValue(Class<?> type) {
        if (type == boolean.class) return true;
        if (type == int.class) return 1;
        if (type == long.class) return 1L;
        if (type == float.class) return 1.0f;
        if (type == double.class) return 1.0d;
        if (type == String.class) return "[]";
        return null;
    }

    @Test
    public void everyJavascriptInterfaceMethodRejectsUnauthorizedRemoteCaller() throws Exception {
        callerUrl = "https://evil.example.com/attack";
        CaspianBridge untrustedBridge = new CaspianBridge(createSpyPorts(), 1);

        int checkedCount = 0;
        List<String> bypassed = new ArrayList<>();
        for (Method m : CaspianBridge.class.getDeclaredMethods()) {
            if (!m.isAnnotationPresent(JavascriptInterface.class)) {
                continue;
            }
            checkedCount++;
            sensitivePortCalls.set(0);

            Class<?>[] paramTypes = m.getParameterTypes();
            Object[] args = new Object[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                args[i] = defaultArgValue(paramTypes[i]);
            }
            m.invoke(untrustedBridge, args);

            if (sensitivePortCalls.get() > 0) {
                bypassed.add(m.getName() + "(" + paramTypes.length + " args)");
            }
        }

        assertTrue("Expected at least 100 @JavascriptInterface methods, found " + checkedCount, checkedCount >= 100);
        assertTrue("Unauthorized caller reached ports via: " + bypassed, bypassed.isEmpty());
    }

    @Test
    public void controlSheetCallerIsAuthorizedForLocalUiMethods() {
        CaspianBridge controlSheetBridge = new CaspianBridge(createSpyPorts());

        assertEquals("1.3.56-BetaC", controlSheetBridge.getAppVersionName());
        controlSheetBridge.savePref("sound_muted", "true");
        assertEquals("true", testPrefs.getString("sound_muted", "false"));
    }

    @Test
    public void caspianBridgeHasNoMainActivityDependency() {
        for (Field f : CaspianBridge.class.getDeclaredFields()) {
            assertFalse("Field references MainActivity: " + f.getName(),
                    f.getType().getName().endsWith("MainActivity"));
        }
        for (java.lang.reflect.Constructor<?> c : CaspianBridge.class.getConstructors()) {
            for (Class<?> param : c.getParameterTypes()) {
                assertFalse("Constructor references MainActivity",
                        param.getName().endsWith("MainActivity"));
            }
        }
    }
}
