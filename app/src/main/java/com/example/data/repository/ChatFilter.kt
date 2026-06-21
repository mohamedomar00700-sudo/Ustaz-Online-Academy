package com.example.data.repository

import java.util.regex.Pattern

object ChatFilter {

    /**
     * Filters a chat message text to strictly prevent sharing external contact info.
     * Blocks email addresses, phone numbers (digits or words), and clever workarounds
     * like putting digits on separate lines or characters inside them.
     */
    fun filterAndCheck(messageText: String): FilterResult {
        if (messageText.isBlank()) return FilterResult(isBlocked = false, filteredText = messageText)

        // 1. Convert Arabic numerals, Persian numerals, and number words to English digits
        val normalizedNumbers = convertNumberWordsAndLocales(messageText)

        // 2. Remove tricky distractions (dashes, dots, underscores, slashes, spaces, line breaks, commas, brackets)
        // inside potentially leaked numbers.
        val squeesedText = normalizedNumbers
            .replace(Regex("[\\s\\-\\.\\_\\/\\,\\(\\)\\[\\]\\*\\n\\r]"), "")
            .lowercase()

        // 3. Regular Expression to catch E-mail leaks
        // Standard email regex or containing words like [at/dot/gmail/yahoo/hotmail]
        val emailPattern = Pattern.compile(
            "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b",
            Pattern.CASE_INSENSITIVE
        )
        val wordEmailLeak = squeesedText.contains("@") || 
                squeesedText.contains("gmail") || 
                squeesedText.contains("yahoo") || 
                squeesedText.contains("hotmail") ||
                squeesedText.contains("إيميل") || 
                squeesedText.contains("ايميل") ||
                squeesedText.contains("بريد")

        // 4. Regular expression to catch sequences of digits that look like phone numbers
        // Most phone numbers in Arab region (Egypt, Gulf, etc.) are 9 to 11 digits.
        // We block ANY contiguous digit sequence of 7 or more digits to prevent phone/social IDs.
        val phoneDigitPattern = Pattern.compile("\\d{7,}")

        val hasEmail = emailPattern.matcher(normalizedNumbers).find() || wordEmailLeak
        val hasPhone = phoneDigitPattern.matcher(squeesedText).find()

        if (hasEmail || hasPhone) {
            return FilterResult(
                isBlocked = true,
                filteredText = "[⚠️ تم حجب الرسالة تلقائياً لمخالفة شروط وبنود الأكاديمية وصيانة خصوصية البيانات]"
            )
        }

        return FilterResult(isBlocked = false, filteredText = messageText)
    }

    private fun convertNumberWordsAndLocales(input: String): String {
        var text = input
        // Standard Arabic/Hindi numerals to English digits
        val mapHindiNumerals = mapOf(
            '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
            '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
        )
        val sb = StringBuilder()
        for (char in text) {
            sb.append(mapHindiNumerals[char] ?: char)
        }
        text = sb.toString()

        // Replace Arabic spoken numbers to digits
        val arabicNumbersMap = mapOf(
            "زيرو" to "0", "صفر" to "0",
            "واحد" to "1", "تنين" to "2", "اثنين" to "2", "إثنين" to "2",
            "ثلاثة" to "3", "تلاتة" to "3", "تلاته" to "3",
            "اربعة" to "4", "أربعة" to "4", "اربع" to "4",
            "خمسة" to "5", "خمسه" to "5", "خمس" to "5",
            "ستة" to "6", "سته" to "6", "ست" to "6",
            "سبعة" to "7", "سبعه" to "7", "سبع" to "7",
            "ثمانية" to "8", "ثمانيه" to "8", "تمانية" to "8", "تمانيه" to "8", "تمان" to "8",
            "تسعة" to "9", "تسعه" to "9", "تسع" to "9"
        )

        // Replace English spoken numbers to digits
        val englishNumbersMap = mapOf(
            "zero" to "0", "one" to "1", "two" to "2", "three" to "3",
            "four" to "4", "five" to "5", "six" to "6", "seven" to "7",
            "eight" to "8", "nine" to "9"
        )

        // Lowercase text or convert word-by-word
        for ((word, num) in arabicNumbersMap) {
            text = text.replace(word, num)
        }
        for ((word, num) in englishNumbersMap) {
            text = text.replace(word, num)
        }

        return text
    }

    data class FilterResult(
        val isBlocked: Boolean,
        val filteredText: String
    )
}
