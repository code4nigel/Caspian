package com.caspian.betac.browser;

import android.annotation.SuppressLint;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * FlowMotion - Unified HyperOS interruptible spring and adaptive frost motion engine.
 */
public final class FlowMotion {

    /**
     * Immutable spring configuration pairing damping ratio and stiffness.
     */
    public static final class SpringPreset {
        public final float dampingRatio;
        public final float stiffness;

        public SpringPreset(float dampingRatio, float stiffness) {
            this.dampingRatio = dampingRatio;
            this.stiffness = stiffness;
        }
    }

    public static final SpringPreset SHEET_PRESENT = new SpringPreset(0.86f, 420f);
    public static final SpringPreset CARD_MORPH = new SpringPreset(0.82f, 520f);
    public static final SpringPreset TAP_FEEDBACK = new SpringPreset(0.84f, 900f);

    public static final float TAP_FEEDBACK_SCALE = 0.97f;
    public static final float SHEET_BACKDROP_SCALE = 0.94f;
    public static final float SHEET_BACKDROP_RADIUS_DP = 18f;
    public static final float FROST_BLUR_RADIUS_PX = 24f;

    private static final int SCRIM_DARK_BLUR = 0x33000000;
    private static final int SCRIM_LIGHT_BLUR = 0x24000000;
    private static final int SCRIM_DARK_FALLBACK = 0x8C000000;
    private static final int SCRIM_LIGHT_FALLBACK = 0x59000000;

    private static final WeakHashMap<View, Map<DynamicAnimation.ViewProperty, SpringAnimation>> sSpringMap =
            new WeakHashMap<>();

    private FlowMotion() {}

    private static synchronized SpringAnimation getAttachedSpring(
            View view, DynamicAnimation.ViewProperty property) {
        if (view == null || property == null) return null;
        Map<DynamicAnimation.ViewProperty, SpringAnimation> map = sSpringMap.get(view);
        return map != null ? map.get(property) : null;
    }

    private static synchronized void setAttachedSpring(
            View view, DynamicAnimation.ViewProperty property, SpringAnimation spring) {
        if (view == null || property == null) return;
        Map<DynamicAnimation.ViewProperty, SpringAnimation> map = sSpringMap.get(view);
        if (map == null) {
            map = new HashMap<>();
            sSpringMap.put(view, map);
        }
        if (spring != null) {
            map.put(property, spring);
        } else {
            map.remove(property);
        }
    }

    /**
     * Creates or retrieves an interruptible SpringAnimation on a specific view property.
     */
    public static SpringAnimation createSpring(
            View view,
            DynamicAnimation.ViewProperty property,
            float dampingRatio,
            float stiffness) {
        if (view == null || property == null) return null;
        SpringAnimation spring = getAttachedSpring(view, property);
        if (spring == null) {
            spring = new SpringAnimation(view, property);
            setAttachedSpring(view, property, spring);
        }
        SpringForce force = spring.getSpring();
        if (force == null) {
            force = new SpringForce();
            spring.setSpring(force);
        }
        force.setDampingRatio(dampingRatio);
        force.setStiffness(stiffness);
        return spring;
    }

    /**
     * Animates a view property to targetValue using a SpringPreset.
     */
    public static SpringAnimation animateSpring(
            View view,
            DynamicAnimation.ViewProperty property,
            float targetValue,
            SpringPreset preset) {
        SpringPreset resolved = preset != null ? preset : SHEET_PRESENT;
        return animateSpring(view, property, targetValue, resolved.dampingRatio, resolved.stiffness);
    }

    /**
     * Animates a view property to targetValue using explicit spring parameters.
     */
    public static SpringAnimation animateSpring(
            View view,
            DynamicAnimation.ViewProperty property,
            float targetValue,
            float dampingRatio,
            float stiffness) {
        SpringAnimation spring = createSpring(view, property, dampingRatio, stiffness);
        if (spring != null && spring.getSpring() != null) {
            spring.getSpring().setFinalPosition(targetValue);
            spring.start();
        }
        return spring;
    }

    /**
     * Animates a view property to targetValue while preserving initial gesture velocity.
     */
    public static SpringAnimation animateSpringWithVelocity(
            View view,
            DynamicAnimation.ViewProperty property,
            float targetValue,
            float startVelocity,
            SpringPreset preset) {
        SpringPreset resolved = preset != null ? preset : SHEET_PRESENT;
        return animateSpringWithVelocity(
                view, property, targetValue, startVelocity, resolved.dampingRatio, resolved.stiffness);
    }

    /**
     * Animates a view property to targetValue while preserving initial gesture velocity.
     */
    public static SpringAnimation animateSpringWithVelocity(
            View view,
            DynamicAnimation.ViewProperty property,
            float targetValue,
            float startVelocity,
            float dampingRatio,
            float stiffness) {
        SpringAnimation spring = createSpring(view, property, dampingRatio, stiffness);
        if (spring != null && spring.getSpring() != null) {
            spring.setStartVelocity(startVelocity);
            spring.getSpring().setFinalPosition(targetValue);
            spring.start();
        }
        return spring;
    }

    /**
     * Cancels any active spring animation for the specified property on this view.
     */
    public static void cancelSpring(View view, DynamicAnimation.ViewProperty property) {
        SpringAnimation spring = getAttachedSpring(view, property);
        if (spring != null && spring.isRunning()) {
            spring.cancel();
        }
    }

    /**
     * Compresses view scale smoothly to 0.97x using TAP_FEEDBACK spring dynamics.
     */
    public static void applyTapPress(View view) {
        if (view == null) return;
        try {
            animateSpring(view, DynamicAnimation.SCALE_X, TAP_FEEDBACK_SCALE, TAP_FEEDBACK);
            animateSpring(view, DynamicAnimation.SCALE_Y, TAP_FEEDBACK_SCALE, TAP_FEEDBACK);
        } catch (Throwable ignored) {}
    }

    /**
     * Releases tap compression back to 1.0x and optionally fires a haptic pulse.
     */
    public static void applyTapRelease(View view, boolean withHaptic) {
        if (view == null) return;
        try {
            animateSpring(view, DynamicAnimation.SCALE_X, 1.0f, TAP_FEEDBACK);
            animateSpring(view, DynamicAnimation.SCALE_Y, 1.0f, TAP_FEEDBACK);
            if (withHaptic) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Attaches interruptible tap spring feedback and haptic pulse to any clickable surface.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachTapFeedback(View view, Runnable onClickAction) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    applyTapPress(v);
                    return true;
                case MotionEvent.ACTION_UP:
                    applyTapRelease(v, true);
                    if (onClickAction != null) {
                        onClickAction.run();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    applyTapRelease(v, false);
                    return true;
            }
            return false;
        });
    }

    /**
     * Computes backdrop scale for normalized sheet dismissal progress [0=presented, 1=dismissed].
     */
    public static float backdropScaleForProgress(float progress) {
        float clamped = clamp01(progress);
        return SHEET_BACKDROP_SCALE + (1.0f - SHEET_BACKDROP_SCALE) * clamped;
    }

    /**
     * Computes backdrop top-corner radius in dp for normalized sheet dismissal progress [0=presented, 1=dismissed].
     */
    public static float backdropCornerRadiusDpForProgress(float progress) {
        float clamped = clamp01(progress);
        return SHEET_BACKDROP_RADIUS_DP * (1.0f - clamped);
    }

    /**
     * Scales the browser backdrop to 0.94x with 18dp rounded top corners as a primary sheet presents.
     */
    public static void presentBackdrop(View backdropContent, boolean animate) {
        if (backdropContent == null) return;
        applyTopCornerRadiusDp(backdropContent, SHEET_BACKDROP_RADIUS_DP);
        if (animate) {
            animateSpring(backdropContent, DynamicAnimation.SCALE_X, SHEET_BACKDROP_SCALE, SHEET_PRESENT);
            animateSpring(backdropContent, DynamicAnimation.SCALE_Y, SHEET_BACKDROP_SCALE, SHEET_PRESENT);
        } else {
            cancelSpring(backdropContent, DynamicAnimation.SCALE_X);
            cancelSpring(backdropContent, DynamicAnimation.SCALE_Y);
            backdropContent.setScaleX(SHEET_BACKDROP_SCALE);
            backdropContent.setScaleY(SHEET_BACKDROP_SCALE);
        }
    }

    /**
     * Updates backdrop scale and top-corner radius interactively from drag progress [0=presented, 1=dismissed].
     */
    public static void updateBackdropDragProgress(View backdropContent, float progress) {
        if (backdropContent == null) return;
        cancelSpring(backdropContent, DynamicAnimation.SCALE_X);
        cancelSpring(backdropContent, DynamicAnimation.SCALE_Y);
        float scale = backdropScaleForProgress(progress);
        float radiusDp = backdropCornerRadiusDpForProgress(progress);
        backdropContent.setScaleX(scale);
        backdropContent.setScaleY(scale);
        applyTopCornerRadiusDp(backdropContent, radiusDp);
    }

    /**
     * Restores the browser backdrop smoothly to 1.0x and clears top-corner clipping.
     */
    public static void dismissBackdrop(View backdropContent, boolean animate) {
        if (backdropContent == null) return;
        applyTopCornerRadiusDp(backdropContent, 0f);
        if (animate) {
            animateSpring(backdropContent, DynamicAnimation.SCALE_X, 1.0f, SHEET_PRESENT);
            animateSpring(backdropContent, DynamicAnimation.SCALE_Y, 1.0f, SHEET_PRESENT);
        } else {
            cancelSpring(backdropContent, DynamicAnimation.SCALE_X);
            cancelSpring(backdropContent, DynamicAnimation.SCALE_Y);
            backdropContent.setScaleX(1.0f);
            backdropContent.setScaleY(1.0f);
        }
    }

    /**
     * Returns the neutral translucent scrim color for blur-capable (API 31+) vs fallback (API 26-30) devices.
     */
    public static int scrimColor(boolean dark, boolean supportsBlur) {
        if (supportsBlur) {
            return dark ? SCRIM_DARK_BLUR : SCRIM_LIGHT_BLUR;
        }
        return dark ? SCRIM_DARK_FALLBACK : SCRIM_LIGHT_FALLBACK;
    }

    /**
     * Applies API 31+ RenderEffect frosted blur to targetView and adaptive neutral scrim tint to scrimView.
     */
    public static void applyAdaptiveFrost(
            View targetView, View scrimView, BrowserChrome palette, boolean enabled) {
        boolean supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
        if (supportsBlur && targetView != null) {
            if (enabled) {
                targetView.setRenderEffect(
                        RenderEffect.createBlurEffect(
                                FROST_BLUR_RADIUS_PX, FROST_BLUR_RADIUS_PX, Shader.TileMode.CLAMP));
            } else {
                targetView.setRenderEffect(null);
            }
        }
        if (scrimView != null) {
            boolean dark = palette != null && palette.dark;
            scrimView.setBackgroundColor(scrimColor(dark, supportsBlur));
        }
    }

    private static void applyTopCornerRadiusDp(View view, float radiusDp) {
        if (radiusDp <= 0f) {
            view.setClipToOutline(false);
            view.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            view.invalidateOutline();
            return;
        }
        int radiusPx = BrowserChrome.dp(view.getContext(), radiusDp);
        if (radiusPx <= 0) {
            view.setClipToOutline(false);
            view.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            view.invalidateOutline();
            return;
        }
        view.setOutlineProvider(
                new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View v, Outline outline) {
                        outline.setRoundRect(0, 0, v.getWidth(), v.getHeight() + radiusPx, radiusPx);
                    }
                });
        view.setClipToOutline(true);
        view.invalidateOutline();
    }

    private static float clamp01(float value) {
        if (value <= 0f) return 0f;
        if (value >= 1f) return 1f;
        return value;
    }
}
