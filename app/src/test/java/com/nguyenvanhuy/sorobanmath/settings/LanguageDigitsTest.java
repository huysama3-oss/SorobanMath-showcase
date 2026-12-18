package com.nguyenvanhuy.sorobanmath.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.text.NumberFormat;
import java.util.Locale;

// Mọi ngôn ngữ trong Cài đặt phải ra chữ số 0–9: đề bài, bàn phím số và bàn tính dùng chung một kiểu chữ số.
// Tiếng Lào có chữ số riêng (໐–໙) nên mã ngôn ngữ kèm -u-nu-latn
public class LanguageDigitsTest {

    @Test
    public void everyLanguageFormatsLatinDigits() {
        assertEquals(AppSettings.LANGUAGE_CODES.length, AppSettings.LANGUAGE_NAMES.length);
        for (String code : AppSettings.LANGUAGE_CODES) {
            Locale locale = Locale.forLanguageTag(code);
            assertLatin(code, String.format(locale, "%d + %d = %d", 1234567, 89, 1234656));
            assertLatin(code, NumberFormat.getInstance(locale).format(9876543.21));
        }
    }

    // Mã có -u-nu-latn vẫn đúng ngôn ngữ (Android chọn values-lo theo phần ngôn ngữ)
    @Test
    public void laoKeepsLanguage() {
        Locale lao = Locale.forLanguageTag("lo-u-nu-latn");
        assertEquals("lo", lao.getLanguage());
        assertEquals("latn", lao.getUnicodeLocaleType("nu"));
    }

    private static void assertLatin(String code, String text) {
        for (char ch : text.toCharArray()) {
            assertTrue(code + ": \"" + text + "\" có chữ số không phải 0–9", !Character.isDigit(ch) || (ch >= '0' && ch <= '9'));
        }
    }
}
