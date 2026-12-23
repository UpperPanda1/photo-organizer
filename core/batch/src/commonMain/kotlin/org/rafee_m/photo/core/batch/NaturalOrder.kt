package org.rafee_m.photo.core.batch

/**
 * File names as people order them: "IMG_2" before "IMG_10", letter case ignored. Names that are equal this way
 * ("a1", "A1", "a01") still get a fixed order, so numbering never depends on how the files were listed.
 */
internal object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        var result = 0
        while (result == 0 && i < a.length && j < b.length) {
            if (a[i].isAsciiDigit() && b[j].isAsciiDigit()) {
                val endA = a.digitsEnd(i)
                val endB = b.digitsEnd(j)
                result = compareNumbers(a, i, endA, b, j, endB)
                i = endA
                j = endB
            } else {
                result = a[i++].lowercaseChar().compareTo(b[j++].lowercaseChar())
            }
        }
        if (result == 0) result = (a.length - i).compareTo(b.length - j)
        return if (result != 0) result else a.compareTo(b)
    }

    /** By value without parsing: such a run of digits can be longer than any number type. */
    @Suppress("LongParameterList") // Two ranges: allocating substrings for every comparison would be the alternative.
    private fun compareNumbers(a: String, startA: Int, endA: Int, b: String, startB: Int, endB: Int): Int {
        var i = startA
        var j = startB
        while (i < endA && a[i] == '0') i++
        while (j < endB && b[j] == '0') j++
        var result = (endA - i).compareTo(endB - j)
        while (result == 0 && i < endA) result = a[i++].compareTo(b[j++])
        return result
    }

    private fun Char.isAsciiDigit() = this in '0'..'9'

    private fun String.digitsEnd(from: Int): Int {
        var end = from
        while (end < length && this[end].isAsciiDigit()) end++
        return end
    }
}
