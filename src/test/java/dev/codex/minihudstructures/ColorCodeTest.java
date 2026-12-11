package dev.codex.minihudstructures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorCodeTest
{
    @Test
    void parsesArgbAndRgbColors()
    {
        assertEquals(0x3054CB4E, ColorCode.parseArgb("#3054CB4E", 0));
        assertEquals(0xFF54CB4E, ColorCode.parseArgb("#54cb4e", 0));
    }

    @Test
    void rejectsBadColors()
    {
        assertFalse(ColorCode.isValid("3054CB4E"));
        assertFalse(ColorCode.isValid("#12345G"));
        assertFalse(ColorCode.isValid("#12345"));
        assertTrue(ColorCode.isValid("#FFFFFFFF"));
    }

    @Test
    void appliesIndependentOpacity()
    {
        assertEquals(0x00FF3B30, ColorCode.withOpacity(0xFFFF3B30, 0));
        assertEquals(0x80FF3B30, ColorCode.withOpacity(0xFFFF3B30, 50));
        assertEquals(0xFFFF3B30, ColorCode.withOpacity(0xFFFF3B30, 100));
    }
}
