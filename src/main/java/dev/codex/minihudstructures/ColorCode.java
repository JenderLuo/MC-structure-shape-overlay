package dev.codex.minihudstructures;

import java.util.Locale;

final class ColorCode
{
    private ColorCode()
    {
    }

    static boolean isValid(final String text)
    {
        if (text == null || !text.startsWith("#"))
        {
            return false;
        }

        final String digits = text.substring(1).toUpperCase(Locale.ROOT);

        if (digits.length() != 6 && digits.length() != 8)
        {
            return false;
        }

        for (int index = 0; index < digits.length(); index++)
        {
            if (Character.digit(digits.charAt(index), 16) < 0)
            {
                return false;
            }
        }

        return true;
    }

    static int parseArgb(final String text, final int fallback)
    {
        if (!isValid(text))
        {
            return fallback;
        }

        final String digits = text.substring(1);
        final long value = Long.parseLong(digits, 16);

        return digits.length() == 6 ? (int) (0xFF000000L | value) : (int) value;
    }

    static int withOpacity(final int argb, final int opacityPercent)
    {
        final int clamped = Math.max(0, Math.min(100, opacityPercent));
        final int alpha = Math.round(clamped * 255.0F / 100.0F);
        return (argb & 0x00FFFFFF) | (alpha << 24);
    }
}
