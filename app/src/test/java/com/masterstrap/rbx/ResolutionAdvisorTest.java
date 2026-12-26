package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pure JVM tests for custom resolution validation and wm size parsing. */
public class ResolutionAdvisorTest {

    @Test
    public void acceptsValidCustomResolutionWithSameAspect() {
        ResolutionAdvisor.Check check = ResolutionAdvisor.check("720", "1600", 1080, 2400);
        assertTrue(check.ok);
        assertEquals(720, check.width);
        assertEquals(1600, check.height);
        assertFalse(check.aspectWarning);
    }

    @Test
    public void rejectsNonNumericInput() {
        ResolutionAdvisor.Check check = ResolutionAdvisor.check("abc", "1600", 1080, 2400);
        assertFalse(check.ok);
        assertNotNull(check.error);
    }

    @Test
    public void rejectsOutOfRangeAndTooManyPixels() {
        assertFalse(ResolutionAdvisor.check("100", "1600", 1080, 2400).ok);
        assertFalse(ResolutionAdvisor.check("4097", "1600", 1080, 2400).ok);
        assertFalse(ResolutionAdvisor.check("720", "100", 1080, 2400).ok);
        assertFalse(ResolutionAdvisor.check("4000", "4000", 1080, 2400).ok);
    }

    @Test
    public void warnsWhenAspectRatioDiffersByMoreThan20Percent() {
        ResolutionAdvisor.Check check = ResolutionAdvisor.check("1080", "1080", 1080, 2400);
        assertTrue(check.ok);
        assertTrue(check.aspectWarning);
        assertNotNull(check.warning);
        assertTrue(check.warning.contains("1:1"));
    }

    @Test
    public void aspectAndDescribe() {
        assertEquals("20:9", ResolutionAdvisor.aspect(2400, 1080));
        assertEquals("9:20", ResolutionAdvisor.aspect(1080, 2400));
        assertEquals("1080 × 2400 (9:20)", ResolutionAdvisor.describe(1080, 2400));
        assertEquals("?", ResolutionAdvisor.aspect(0, 0));
    }

    @Test
    public void parsesWmSizeWithAndWithoutOverride() {
        DisplayResolutionManager.WmSize plain = DisplayResolutionManager.parseWmSize(
                "Physical size: 1080x2400\n");
        assertTrue(plain.hasPhysical());
        assertFalse(plain.hasOverride());
        assertEquals(1080, plain.physicalWidth);
        assertEquals(2400, plain.physicalHeight);
        assertEquals("", plain.overrideText());

        DisplayResolutionManager.WmSize overridden = DisplayResolutionManager.parseWmSize(
                "Physical size: 1080x2400\nOverride size: 720x1600\n");
        assertTrue(overridden.hasOverride());
        assertEquals(720, overridden.overrideWidth);
        assertEquals(1600, overridden.overrideHeight);
        assertEquals("720x1600", overridden.overrideText());
        assertEquals("1080 × 2400 (override: 720 × 1600)",
                DisplayResolutionManager.describeWmSize(overridden));

        DisplayResolutionManager.WmSize unknown = DisplayResolutionManager.parseWmSize("garbage");
        assertFalse(unknown.hasPhysical());
        assertFalse(unknown.hasOverride());
        assertNull(null);
        assertEquals("unknown", DisplayResolutionManager.describeWmSize(unknown));
    }

    @Test
    public void modeInfoLabelAndKey() {
        DisplayResolutionManager.ModeInfo mode = new DisplayResolutionManager.ModeInfo(7, 1080, 2400, 120f);
        assertEquals("1080 × 2400 @ 120 Hz", mode.label());
        assertEquals("1080x2400@1200", mode.key());
        assertEquals("120 Hz", DisplayResolutionManager.formatRefresh(119.9f));
        assertEquals("unknown", DisplayResolutionManager.formatRefresh(0f));
    }
}
