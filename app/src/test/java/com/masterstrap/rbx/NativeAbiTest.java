package com.masterstrap.rbx;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

/** Tests for the ARM64-only guard. */
public class NativeAbiTest {

    @After
    public void tearDown() {
        NativeAbi.setTestOverride(null);
    }

    @Test
    public void testOverrideControlsArm64Check() {
        NativeAbi.setTestOverride(true);
        assertTrue(NativeAbi.isArm64OnlyBuild());
        NativeAbi.setTestOverride(false);
        assertFalse(NativeAbi.isArm64OnlyBuild());
    }

    @Test
    public void describeAbisNeverReturnsNull() {
        NativeAbi.setTestOverride(true);
        assertNotNull(NativeAbi.describeAbis());
    }
}
