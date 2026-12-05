package com.caspian.betac;

import android.annotation.SuppressLint;
import android.view.View;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import com.caspian.betac.browser.FlowMotion;

/**
 * CaspianPhysics - Centralized fluid physics engine delegating spring motion to FlowMotion.
 */
public final class CaspianPhysics {

    // Spring damping presets
    public static final float DAMPING_BOUNCY = 0.58f;
    public static final float DAMPING_SMOOTH = FlowMotion.SHEET_PRESENT.dampingRatio;
    public static final float DAMPING_SNAPPY = FlowMotion.TAP_FEEDBACK.dampingRatio;

    // Spring stiffness presets
    public static final float STIFFNESS_PLAYFUL = 450f;
    public static final float STIFFNESS_RESPONSIVE = FlowMotion.CARD_MORPH.stiffness;
    public static final float STIFFNESS_SNAPPY = FlowMotion.TAP_FEEDBACK.stiffness;

    private CaspianPhysics() {}

    /**
     * Creates or retrieves an interruptible SpringAnimation on a specific view property.
     */
    public static SpringAnimation createSpring(View view, DynamicAnimation.ViewProperty property,
                                              float dampingRatio, float stiffness) {
        return FlowMotion.createSpring(view, property, dampingRatio, stiffness);
    }

    /**
     * Animate a view property to a target value using spring dynamics.
     */
    public static SpringAnimation animateSpring(View view, DynamicAnimation.ViewProperty property,
                                                float targetValue, float dampingRatio, float stiffness) {
        return FlowMotion.animateSpring(view, property, targetValue, dampingRatio, stiffness);
    }

    /**
     * Animate a view property to target value with initial velocity preservation.
     */
    public static SpringAnimation animateSpringWithVelocity(View view, DynamicAnimation.ViewProperty property,
                                                            float targetValue, float startVelocity,
                                                            float dampingRatio, float stiffness) {
        return FlowMotion.animateSpringWithVelocity(
                view, property, targetValue, startVelocity, dampingRatio, stiffness);
    }

    /**
     * Cancels any active spring animations for the specified property on this view.
     */
    public static void cancelSpring(View view, DynamicAnimation.ViewProperty property) {
        FlowMotion.cancelSpring(view, property);
    }

    /**
     * Applies tactile press compression via FlowMotion TAP_FEEDBACK.
     */
    public static void applyPressSquish(View view) {
        FlowMotion.applyTapPress(view);
    }

    /**
     * Releases tap compression smoothly back to 1.0x via FlowMotion TAP_FEEDBACK.
     */
    public static void applyReleasePop(View view) {
        FlowMotion.applyTapRelease(view, false);
    }

    /**
     * Attaches interruptible spring touch feedback and haptic pulse to any interactive button or card.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachSpringTouchFeedback(View view, Runnable onClickAction) {
        FlowMotion.attachTapFeedback(view, onClickAction);
    }

    /**
     * Applies dynamic drag tilt based on horizontal velocity or delta.
     */
    public static void applyDragTilt(View view, float velocityX, float maxAngleDeg) {
        float tilt = (velocityX / 220f);
        if (tilt > maxAngleDeg) tilt = maxAngleDeg;
        if (tilt < -maxAngleDeg) tilt = -maxAngleDeg;
        animateSpring(view, DynamicAnimation.ROTATION, tilt, DAMPING_SMOOTH, STIFFNESS_RESPONSIVE);
    }

    /**
     * Resets rotation tilt back to 0 with elastic spring.
     */
    public static void resetDragTilt(View view) {
        animateSpring(view, DynamicAnimation.ROTATION, 0f, DAMPING_BOUNCY, STIFFNESS_PLAYFUL);
    }

    /**
     * Flings a view smoothly using spring dynamics while respecting screen boundaries.
     * Conserves initial touch gesture velocity and bounces smoothly if boundary is hit.
     */
    public static void flingToRestWithSpring(View view, float velX, float velY,
                                            float minX, float maxX,
                                            float minY, float maxY) {
        float currentX = view.getX();
        float currentY = view.getY();

        // Project momentum rest target based on velocity
        float targetX = currentX + (velX * 0.16f);
        float targetY = currentY + (velY * 0.16f);

        // Clamp to screen boundaries
        if (targetX < minX) targetX = minX;
        if (targetX > maxX) targetX = maxX;
        if (targetY < minY) targetY = minY;
        if (targetY > maxY) targetY = maxY;

        cancelSpring(view, DynamicAnimation.X);
        cancelSpring(view, DynamicAnimation.Y);

        animateSpringWithVelocity(view, DynamicAnimation.X, targetX, velX, DAMPING_BOUNCY, STIFFNESS_RESPONSIVE);
        animateSpringWithVelocity(view, DynamicAnimation.Y, targetY, velY, DAMPING_BOUNCY, STIFFNESS_RESPONSIVE);
        resetDragTilt(view);
    }

    /**
     * Expands a satellite dock container smoothly from its collapsed ball.
     */
    public static void expandDockWithSpring(View container, View ballView, View contentView) {
        if (ballView != null) ballView.setVisibility(View.GONE);
        if (contentView != null) {
            contentView.setVisibility(View.VISIBLE);
            contentView.setScaleX(0.72f);
            contentView.setScaleY(0.72f);
            contentView.setAlpha(0.3f);
            animateSpring(contentView, DynamicAnimation.SCALE_X, 1.0f, DAMPING_BOUNCY, STIFFNESS_RESPONSIVE);
            animateSpring(contentView, DynamicAnimation.SCALE_Y, 1.0f, DAMPING_BOUNCY, STIFFNESS_RESPONSIVE);
            contentView.animate().alpha(1.0f).setDuration(160).start();
        }
    }

    /**
     * Collapses a satellite dock container back into its liquid glass ball.
     */
    public static void collapseDockWithSpring(View container, View ballView, View contentView) {
        if (contentView != null) {
            contentView.animate()
                    .scaleX(0.7f)
                    .scaleY(0.7f)
                    .alpha(0.0f)
                    .setDuration(140)
                    .withEndAction(() -> {
                        contentView.setVisibility(View.GONE);
                        if (ballView != null) {
                            ballView.setVisibility(View.VISIBLE);
                            ballView.setScaleX(0.6f);
                            ballView.setScaleY(0.6f);
                            animateSpring(ballView, DynamicAnimation.SCALE_X, 1.0f, DAMPING_BOUNCY, STIFFNESS_PLAYFUL);
                            animateSpring(ballView, DynamicAnimation.SCALE_Y, 1.0f, DAMPING_BOUNCY, STIFFNESS_PLAYFUL);
                        }
                    })
                    .start();
        } else if (ballView != null) {
            ballView.setVisibility(View.VISIBLE);
        }
    }
}
