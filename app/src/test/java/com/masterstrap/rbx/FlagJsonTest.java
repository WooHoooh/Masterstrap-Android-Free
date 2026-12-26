package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tests for FastFlag JSON parsing, encoding and normalization. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FlagJsonTest {

    @Test
    public void parsesScalarValuesAndSkipsNestedOnes() {
        FlagJson.ParseResult result = FlagJson.parseObject(
                "{\"DFIntTaskSchedulerTargetFps\":60,\"FFlagDebugSkyGray\":\"True\","
                        + "\"bad-key\":1,\"nested\":{\"a\":1},\"flag_ok\":false}");
        assertEquals(60, ((Number) result.flags.get("DFIntTaskSchedulerTargetFps")).intValue());
        assertEquals("True", result.flags.get("FFlagDebugSkyGray"));
        assertFalse(result.flags.containsKey("bad-key"));
        assertFalse(result.flags.containsKey("nested"));
        assertEquals(2, result.skipped);
    }

    @Test
    public void rejectsInvalidTopLevelValues() {
        expectInvalid("");
        expectInvalid("not json");
        expectInvalid("[1,2,3]");
        expectInvalid("{\"a\":1} trailing");
    }

    @Test
    public void parseValueHandlesBooleansNumbersAndText() {
        assertEquals(Boolean.TRUE, FlagJson.parseValue("true"));
        assertEquals(Boolean.FALSE, FlagJson.parseValue("false"));
        assertEquals(922, ((Number) FlagJson.parseValue("922")).intValue());
        assertEquals("hello", FlagJson.parseValue("hello"));
        // org.json treats unquoted True as a boolean; the editor normalizes it to "True".
        assertEquals(Boolean.TRUE, FlagJson.parseValue("True"));
        assertEquals("True", FlagJson.normalizeImported(FlagJson.parseValue("True")));
        try {
            FlagJson.parseValue("{\"a\":1}");
            fail("Objects must be rejected as single values");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
        try {
            FlagJson.parseValue("  ");
            fail("Empty values must be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @Test
    public void canonicalComparisonTreatsStringsAndPrimitivesEqually() {
        assertTrue(FlagJson.valuesEqual("True", true));
        assertTrue(FlagJson.valuesEqual("true", "True"));
        assertTrue(FlagJson.valuesEqual("1", 1));
        assertTrue(FlagJson.valuesEqual(922, "922"));
        assertFalse(FlagJson.valuesEqual("False", "True"));
        assertFalse(FlagJson.valuesEqual(1, 2));
    }

    @Test
    public void encodesBooleansAsStringlyTypedTrueFalse() {
        Map<String, Object> flags = new LinkedHashMap<>();
        flags.put("FFlagTest", Boolean.TRUE);
        flags.put("FIntTest", 60);
        flags.put("SFlagTest", "abc");
        flags.put("DFlagOff", Boolean.FALSE);
        String json = FlagJson.stringify(flags, true);
        assertTrue(json.contains("\"FFlagTest\": \"True\""));
        assertTrue(json.contains("\"DFlagOff\": \"False\""));
        assertTrue(json.contains("\"FIntTest\": 60"));
        assertTrue(json.contains("\"SFlagTest\": \"abc\""));
        // Keys are sorted.
        assertTrue(json.indexOf("DFlagOff") < json.indexOf("FFlagTest"));
    }

    @Test
    public void normalizesImportedBooleans() {
        assertEquals("True", FlagJson.normalizeImported(Boolean.TRUE));
        assertEquals("False", FlagJson.normalizeImported(Boolean.FALSE));
        assertEquals(12, FlagJson.normalizeImported(12));
    }

    @Test
    public void keyValidation() {
        assertTrue(FlagJson.isValidKey("DFIntTaskSchedulerTargetFps"));
        assertFalse(FlagJson.isValidKey("bad-key"));
        assertFalse(FlagJson.isValidKey(""));
        assertFalse(FlagJson.isValidKey("has space"));
        assertFalse(FlagJson.isValidKey(null));
    }

    private static void expectInvalid(String raw) {
        try {
            FlagJson.parseObject(raw);
            fail("Expected IllegalArgumentException for: " + raw);
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
}
