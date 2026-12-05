package com.caspian.betac.browser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class FlowMotionTest {

    @Test
    public void exposesExactHyperOsSpringPresetsAndTapScale() {
        assertEquals(0.86f, FlowMotion.SHEET_PRESENT.dampingRatio, 0.0001f);
        assertEquals(420f, FlowMotion.SHEET_PRESENT.stiffness, 0.0001f);

        assertEquals(0.82f, FlowMotion.CARD_MORPH.dampingRatio, 0.0001f);
        assertEquals(520f, FlowMotion.CARD_MORPH.stiffness, 0.0001f);

        assertEquals(0.84f, FlowMotion.TAP_FEEDBACK.dampingRatio, 0.0001f);
        assertEquals(900f, FlowMotion.TAP_FEEDBACK.stiffness, 0.0001f);
        assertEquals(0.97f, FlowMotion.TAP_FEEDBACK_SCALE, 0.0001f);

        assertEquals(0.94f, FlowMotion.SHEET_BACKDROP_SCALE, 0.0001f);
        assertEquals(18f, FlowMotion.SHEET_BACKDROP_RADIUS_DP, 0.0001f);
        assertEquals(24f, FlowMotion.FROST_BLUR_RADIUS_PX, 0.0001f);
    }

    @Test
    public void computesClampedBackdropScaleAndCornerRadiusFromDragProgress() {
        assertEquals(0.94f, FlowMotion.backdropScaleForProgress(0f), 0.0001f);
        assertEquals(0.97f, FlowMotion.backdropScaleForProgress(0.5f), 0.0001f);
        assertEquals(1.00f, FlowMotion.backdropScaleForProgress(1f), 0.0001f);
        assertEquals(0.94f, FlowMotion.backdropScaleForProgress(-0.5f), 0.0001f);
        assertEquals(1.00f, FlowMotion.backdropScaleForProgress(1.5f), 0.0001f);

        assertEquals(18f, FlowMotion.backdropCornerRadiusDpForProgress(0f), 0.0001f);
        assertEquals(9f, FlowMotion.backdropCornerRadiusDpForProgress(0.5f), 0.0001f);
        assertEquals(0f, FlowMotion.backdropCornerRadiusDpForProgress(1f), 0.0001f);
        assertEquals(18f, FlowMotion.backdropCornerRadiusDpForProgress(-0.5f), 0.0001f);
        assertEquals(0f, FlowMotion.backdropCornerRadiusDpForProgress(1.5f), 0.0001f);
    }

    @Test
    public void scrimColorAdaptsBetweenBlurCapableAndFallbackModes() {
        int lightBlur = FlowMotion.scrimColor(false, true);
        int darkBlur = FlowMotion.scrimColor(true, true);
        int lightFallback = FlowMotion.scrimColor(false, false);
        int darkFallback = FlowMotion.scrimColor(true, false);

        assertNotEquals(lightBlur, darkBlur);
        assertNotEquals(lightFallback, darkFallback);
        assertNotEquals(lightBlur, lightFallback);
        assertNotEquals(darkBlur, darkFallback);

        // Fallback scrims on API 26-30 use higher opacity than API 31+ RenderEffect blur scrims
        assertTrue(((lightFallback >>> 24) & 0xFF) > ((lightBlur >>> 24) & 0xFF));
        assertTrue(((darkFallback >>> 24) & 0xFF) > ((darkBlur >>> 24) & 0xFF));

        // Scrims remain neutral black with alpha only (no RGB color tint)
        assertEquals(0, lightBlur & 0x00FFFFFF);
        assertEquals(0, darkBlur & 0x00FFFFFF);
        assertEquals(0, lightFallback & 0x00FFFFFF);
        assertEquals(0, darkFallback & 0x00FFFFFF);
    }
}
