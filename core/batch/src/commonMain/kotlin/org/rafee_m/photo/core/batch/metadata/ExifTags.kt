@file:Suppress("MagicNumber") // The numbers are the tags of the EXIF standard.

package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.CAMERA
import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.OTHER
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE

/** What to do with one value of a metadata block. */
internal sealed interface Rule {
    /** Needed to show the picture as it is: always stays, says nothing about anybody. */
    data object Keep : Rule

    data class Goes(val with: MetadataKind) : Rule

    /** Technical (resolution, versions): goes with [OTHER], but is not worth telling the user. */
    data object Minor : Rule

    /** Cannot be read, or is not known: goes whenever anything goes. */
    data object Unreadable : Rule

    /** Part of a hidden video or an HDR map: stays and goes with it. */
    data object HiddenVideo : Rule
    data object HdrMap : Rule

    /** Lists the parts behind the picture, for either of them. */
    data object Container : Rule
}

internal object ExifTag {
    const val ORIENTATION = 0x0112
    const val THUMBNAIL_AT = 0x0201
    const val THUMBNAIL_SIZE = 0x0202
    const val EXIF_IFD = 0x8769
    const val GPS_IFD = 0x8825
    const val INTEROP_IFD = 0xA005
    const val COLOR_SPACE = 0xA001
    const val INTEROP_INDEX = 0x0001
    const val INTEROP_VERSION = 0x0002
    const val USER_COMMENT = 0x9286
}

/** The first block, that of the small preview, and the EXIF block share one numbering. */
internal fun exifRule(tag: Int): Rule = ExifRules[tag] ?: Rule.Unreadable

private val ExifRules: Map<Int, Rule> = buildMap {
    fun all(rule: Rule, vararg tags: Int) = tags.forEach { put(it, rule) }
    fun allFrom(first: Int, last: Int, rule: Rule) {
        for (tag in first..last) put(tag, rule)
    }
    // Rotation, colour space, gamma, where colour samples lie, colour profile.
    all(Rule.Keep, 0x0112, 0xA001, 0xA500, 0x0211, 0x0213, 0x0214, 0x013E, 0x013F, 0x8773)
    all(Rule.Goes(DATE), 0x0132, 0x9003, 0x9004, 0x9010, 0x9011, 0x9012, 0x9290, 0x9291, 0x9292)
    all(Rule.Goes(CAMERA), 0x010F, 0x0110, 0x013C, 0xC614, 0xC62F)
    // Exposure and what the camera measured.
    all(Rule.Goes(CAMERA), 0x829A, 0x829D, 0x8822, 0x8824, 0x8827, 0x8828, 0x882A)
    allFrom(0x8830, 0x8835, Rule.Goes(CAMERA))
    allFrom(0x9201, 0x920A, Rule.Goes(CAMERA))
    allFrom(0x9400, 0x9405, Rule.Goes(CAMERA))
    all(
        Rule.Goes(CAMERA),
        0x9214,
        0xA20B,
        0xA20C,
        0xA20E,
        0xA20F,
        0xA210,
        0xA214,
        0xA215,
        0xA217,
        0xA300,
        0xA301,
        0xA302,
    )
    allFrom(0xA401, 0xA40C, Rule.Goes(CAMERA))
    // Unique photo id, serial numbers and lens, firmware, composite exposures.
    all(Rule.Goes(CAMERA), 0xA420, 0xA431, 0xA432, 0xA433, 0xA434, 0xA435, 0xA439, 0xA460, 0xA461, 0xA462)
    // Description, artist, copyright, comment, Windows' title to subject, rating, owner, title, photographer, editor.
    all(Rule.Goes(PEOPLE), 0x010E, 0x013B, 0x8298, 0x9286, 0x4746, 0x4749, 0xA430, 0xA436, 0xA437, 0xA438)
    allFrom(0x9C9B, 0x9C9F, Rule.Goes(PEOPLE))
    // Software, sound file.
    all(Rule.Goes(OTHER), 0x0131, 0x000B, 0xA004, 0xA43A, 0xA43B, 0xA43C)
    // Sizes, resolution, versions, and how the small preview is stored.
    all(Rule.Minor, 0x00FE, 0x00FF, 0x0100, 0x0101, 0x0102, 0x0103, 0x0106, 0x0111, 0x0115, 0x0116, 0x0117, 0x011A)
    all(Rule.Minor, 0x011B, 0x011C, 0x0128, 0x0212, 0x9000, 0x9101, 0x9102, 0xA000, 0xA002, 0xA003)
}

/** Position, direction, speed and the like; [DATE] for the time the satellites gave. */
internal fun gpsRule(tag: Int): Rule = when (tag) {
    0x0007, 0x001D -> Rule.Goes(DATE)
    // Some phones write these also without a position.
    0x0000, 0x0012, 0x001B -> Rule.Minor
    in 0x0001..0x001F -> Rule.Goes(LOCATION)
    else -> Rule.Unreadable
}

internal fun interopRule(tag: Int): Rule =
    if (tag == ExifTag.INTEROP_INDEX || tag == ExifTag.INTEROP_VERSION) Rule.Keep else Rule.Minor
