package org.rafee_m.photo.core.batch

/**
 * A group's new name with the place of its numbers left open: [texts] with one of [numbers] between each two.
 * [missing]: a value the pattern asks for is not known for this photo.
 */
internal class NewName(val texts: List<String>, val numbers: List<NamePart.Number>, val missing: Boolean) {
    /** Equal for two photos that differ in the number only. */
    val template: String by lazy(LazyThreadSafetyMode.NONE) { nameKey(texts.joinToString("\u0000")) }

    /** The largest number of the photo at [place] (from 0). */
    fun largestNumber(place: Int): Long = numbers.maxOf { it.at(place) }

    /** The name at [place], cut to [maxBytes] when needed; its numbers are never cut. */
    fun at(place: Int, autoDigits: Int, maxBytes: Int): String {
        val name = join(texts, place, autoDigits)
        if (!name.isLongerThan(maxBytes)) return name
        val shorter = texts.toMutableList()
        while (join(shorter, place, autoDigits).utf8Size() > maxBytes) {
            val longest = shorter.indices.maxBy { shorter[it].length }
            if (shorter[longest].isEmpty()) break
            shorter[longest] = shorter[longest].dropLastCharacter()
        }
        return join(shorter, place, autoDigits)
    }

    private fun join(texts: List<String>, place: Int, autoDigits: Int): String {
        if (numbers.isEmpty()) return texts.first().trimmedName()
        return buildString {
            texts.forEachIndexed { index, text ->
                append(text)
                numbers.getOrNull(index)?.let { number ->
                    val digits = if (number.digits == NamePart.AUTO_DIGITS) autoDigits else number.digits
                    append(number.at(place).toString().padStart(digits, '0'))
                }
            }
        }.trimmedName()
    }

    private fun NamePart.Number.at(place: Int): Long = start + place.toLong() * step
}

/** Fills the pattern of [rule] with one group's values; [time] is null when the pattern needs none. */
internal fun newNameOf(rule: RenameRule, group: PhotoGroup, time: PhotoTime?): NewName {
    val texts = mutableListOf<String>()
    val numbers = mutableListOf<NamePart.Number>()
    val text = StringBuilder()
    var missing = false
    var skipSeparator = false
    fun append(value: String) {
        text.append(if (skipSeparator && value.firstOrNull() in Separators) value.drop(1) else value)
        skipSeparator = false
    }
    for (part in rule.pattern.parts) {
        if (part is NamePart.Number) {
            texts += text.toString().inCase(rule.letterCase)
            numbers += part
            text.clear()
            skipSeparator = false
            continue
        }
        val value = valueOf(part, rule, group.lead, time)
        if (value != null) {
            append(value)
        } else {
            // Without the value, one of the separators around it goes too: "Trip_{camera}_1" gives "Trip_1".
            missing = true
            if (text.lastOrNull() in Separators) text.setLength(text.length - 1) else skipSeparator = true
        }
    }
    texts += text.toString().inCase(rule.letterCase)
    return NewName(texts, numbers, missing)
}

/** Where Android mounts the internal storage and each card: "0" and "1A2B-3C4D" are no folder names of the user's. */
private val StorageRoot = Regex("""/storage/(emulated/\d+|[^/]+)""")

private val Separators = setOf('_', '-', ' ', '.')

private fun valueOf(part: NamePart, rule: RenameRule, file: RenameFile, time: PhotoTime?): String? = when (part) {
    is NamePart.Text -> part.text
    is NamePart.Number -> null
    is NamePart.Time -> time?.let(part.format::write)
    is NamePart.OldName -> {
        val old = rule.replacements.fold(stemOf(file.name)) { name, change ->
            if (change.find.isEmpty()) name else name.replace(change.find, change.with, change.ignoreCase)
        }
        (part.slice?.of(old) ?: old).safeForNames()
    }
    is NamePart.Field -> when (part.field) {
        FileField.FOLDER -> file.folder.takeUnless(StorageRoot::matches)?.substringAfterLast('/')
        FileField.CAMERA -> file.camera
        FileField.WIDTH -> file.width?.toString()
        FileField.HEIGHT -> file.height?.toString()
        FileField.TYPE -> if (kindOf(extensionOf(file.name)) == FileKind.VIDEO) "VID" else "IMG"
    }?.trim()?.takeIf { it.isNotEmpty() }?.safeForNames()
}
