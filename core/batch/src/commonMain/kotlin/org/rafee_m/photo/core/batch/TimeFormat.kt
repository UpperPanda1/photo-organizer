package org.rafee_m.photo.core.batch

/**
 * How a date is written in a name, such as `YYYY-MM-DD` or `hh.mm.ss`. Digits are always 0–9, whatever the phone's
 * language, so names sort the same everywhere.
 */
class TimeFormat private constructor(private val text: String, private val pieces: List<Any>) {
    internal fun write(time: PhotoTime): String =
        pieces.joinToString("") { if (it is Unit) it.write(time) else it.toString() }

    override fun equals(other: Any?) = other is TimeFormat && other.text == text

    override fun hashCode() = text.hashCode()

    override fun toString() = text

    /** Longest first: "MMMM" is read before "MM". Capital M is the month, small m the minute. */
    private enum class Unit(val sign: String, val value: (PhotoTime) -> Int) {
        YEAR("YYYY", PhotoTime::year),
        MONTH_NAME("MMMM", PhotoTime::month),
        MONTH_SHORT("MMM", PhotoTime::month),
        MILLIS("fff", PhotoTime::millis),
        YEAR_SHORT("YY", PhotoTime::year),
        MONTH("MM", PhotoTime::month),
        DAY("DD", PhotoTime::day),
        HOUR("hh", PhotoTime::hour),
        MINUTE("mm", PhotoTime::minute),
        SECOND("ss", PhotoTime::second),
        ;

        fun write(time: PhotoTime): String = when (this) {
            MONTH_NAME -> Months[value(time) - 1]
            MONTH_SHORT -> Months[value(time) - 1].take(sign.length)
            // As many digits as the sign has letters: 7 is "07", and 2025 is "25" for YY.
            else -> value(time).toString().padStart(sign.length, '0').takeLast(sign.length)
        }
    }

    companion object {
        private val Months = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )

        /** Null when [text] has no date in it, a letter that means nothing, or a sign not allowed in names. */
        internal fun parse(text: String): TimeFormat? {
            val pieces = mutableListOf<Any>()
            var at = 0
            while (at < text.length) {
                val unit = Unit.entries.find { text.startsWith(it.sign, at) }
                if (unit == null && (text[at].isLetter() || text[at].isForbiddenInNames())) return null
                pieces += unit ?: text[at]
                at += unit?.sign?.length ?: 1
            }
            return if (pieces.any { it is Unit }) TimeFormat(text, pieces) else null
        }
    }
}
