package org.rafee_m.photo.core.batch.metadata

import org.rafee_m.photo.core.batch.metadata.MetadataKind.CAMERA
import org.rafee_m.photo.core.batch.metadata.MetadataKind.DATE
import org.rafee_m.photo.core.batch.metadata.MetadataKind.LOCATION
import org.rafee_m.photo.core.batch.metadata.MetadataKind.OTHER
import org.rafee_m.photo.core.batch.metadata.MetadataKind.PEOPLE

/** One XMP namespace: names that have a kind of their own, and what all others are. */
private class Vocabulary(val others: Rule, val names: Map<String, Rule> = emptyMap())

/** What the property [name] of [namespace] is. */
internal fun xmpRule(namespace: String, name: String): Rule {
    // ExifTool writes Microsoft's without the last "/".
    val vocabulary = Vocabularies[namespace] ?: Vocabularies["$namespace/"]
    return when {
        namespace in Parts -> Parts.getValue(namespace)
        namespace == CAMERA_APP && name.startsWith("MotionPhoto") -> Rule.HiddenVideo
        namespace == CAMERA_APP && name.startsWith("MicroVideo") -> Rule.HiddenVideo
        vocabulary?.names?.containsKey(name) == true -> vocabulary.names.getValue(name)
        else -> kindByName(name)?.let(Rule::Goes) ?: vocabulary?.others ?: unknown(name)
    }
}

private fun unknown(name: String): Rule = Rule.Goes(if (PlaceName.containsMatchIn(name)) LOCATION else OTHER)

/** Places and dates by the words apps use for them, whoever the app is. */
internal fun kindByName(name: String): MetadataKind? =
    when {
        PositionName.containsMatchIn(name) -> LOCATION
        DateName.containsMatchIn(name) -> DATE
        else -> null
    }

private val PositionName =
    Regex("gps|latitude|longitude|altitude|geotag|locationcreated|locationshown", RegexOption.IGNORE_CASE)
private val PlaceName = Regex("location|city|country|place|address", RegexOption.IGNORE_CASE)
private val DateName = Regex("^(when|date.*|.*date|.*datetime|.*timestamp)$", RegexOption.IGNORE_CASE)

private const val ADOBE = "http://ns.adobe.com/"
private const val CAMERA_APP = "http://ns.google.com/photos/1.0/camera/"

/** What belongs to the parts behind the picture. */
private val Parts: Map<String, Rule> =
    mapOf(
        "http://ns.google.com/photos/1.0/container/" to Rule.Container,
        "${ADOBE}hdr-gain-map/1.0/" to Rule.HdrMap,
        "http://ns.apple.com/HDRGainMap/1.0/" to Rule.HdrMap,
        "http://ns.apple.com/pixeldatainfo/1.0/" to Rule.HdrMap,
        // Whole files in text form, and a note that a second packet follows.
        "http://ns.google.com/photos/1.0/image/" to Rule.Unreadable,
        "http://ns.google.com/photos/1.0/audio/" to Rule.Unreadable,
        "http://ns.google.com/photos/1.0/depthmap/" to Rule.Unreadable,
        "http://ns.adobe.com/xmp/note/" to Rule.Unreadable,
    )

private fun rules(rule: Rule, vararg names: String): Map<String, Rule> = names.associateWith { rule }

private val Vocabularies: Map<String, Vocabulary> =
    mapOf(
        "${ADOBE}exif/1.0/" to
            Vocabulary(
                Rule.Goes(CAMERA),
                rules(Rule.Goes(PEOPLE), "UserComment") +
                    rules(Rule.Unreadable, "MakerNote") +
                    rules(Rule.Goes(DATE), "DateTimeOriginal", "DateTimeDigitized") +
                    rules(
                        Rule.Minor,
                        "ColorSpace",
                        "ComponentsConfiguration",
                        "ExifVersion",
                        "FlashpixVersion",
                        "PixelXDimension",
                        "PixelYDimension",
                        "NativeDigest",
                    ),
            ),
        "http://cipa.jp/exif/1.0/" to Vocabulary(Rule.Goes(CAMERA), rules(Rule.Goes(PEOPLE), "CameraOwnerName")),
        "${ADOBE}exif/1.0/aux/" to Vocabulary(Rule.Goes(CAMERA), rules(Rule.Goes(PEOPLE), "OwnerName")),
        "${ADOBE}tiff/1.0/" to
            Vocabulary(
                Rule.Minor,
                rules(Rule.Keep, "Orientation") +
                    rules(Rule.Goes(CAMERA), "Make", "Model") +
                    rules(Rule.Goes(PEOPLE), "Artist", "Copyright", "ImageDescription") +
                    rules(Rule.Goes(OTHER), "Software"),
            ),
        "${ADOBE}photoshop/1.0/" to
            Vocabulary(
                Rule.Goes(PEOPLE),
                rules(Rule.Goes(LOCATION), "City", "State", "Country") +
                    rules(Rule.Minor, "ColorMode", "ICCProfile") +
                    rules(
                        Rule.Goes(OTHER),
                        "DocumentAncestors",
                        "History",
                        "LegacyIPTCDigest",
                        "SidecarForExtension",
                        "TextLayers",
                        "EmbeddedXMPDigest",
                    ),
            ),
        "http://iptc.org/std/Iptc4xmpCore/1.0/xmlns/" to
            Vocabulary(Rule.Goes(PEOPLE), rules(Rule.Goes(LOCATION), "Location", "CountryCode")),
        "http://iptc.org/std/Iptc4xmpExt/2008-02-29/" to
            Vocabulary(Rule.Goes(PEOPLE), rules(Rule.Goes(OTHER), "DigitalSourceType")),
        "http://purl.org/dc/elements/1.1/" to
            Vocabulary(
                Rule.Goes(PEOPLE),
                rules(Rule.Goes(LOCATION), "coverage") +
                    rules(Rule.Goes(DATE), "date") +
                    rules(Rule.Minor, "format", "type"),
            ),
        "${ADOBE}xap/1.0/" to
            Vocabulary(Rule.Goes(OTHER), rules(Rule.Goes(PEOPLE), "Rating", "Label", "Author", "Nickname")),
        "${ADOBE}xap/1.0/rights/" to Vocabulary(Rule.Goes(PEOPLE)),
        "${ADOBE}lightroom/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://ns.useplus.org/ldf/xmp/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://www.digikam.org/ns/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://ns.microsoft.com/photo/1.0/" to
            Vocabulary(
                Rule.Goes(PEOPLE),
                rules(
                    Rule.Goes(CAMERA),
                    "CameraSerialNumber",
                    "LensManufacturer",
                    "LensModel",
                    "FlashManufacturer",
                    "FlashModel",
                ),
            ),
        // Faces and who they are.
        "http://ns.microsoft.com/photo/1.2/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://www.metadataworkinggroup.com/schemas/regions/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://www.metadataworkinggroup.com/schemas/keywords/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://ns.apple.com/faceinfo/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://ns.acdsee.com/iptc/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        "http://ns.iview-multimedia.com/mediapro/1.0/" to Vocabulary(Rule.Goes(PEOPLE)),
        CAMERA_APP to
            Vocabulary(
                Rule.Goes(OTHER),
                rules(
                    Rule.Unreadable,
                    "HdrPlusMakernote",
                    "HDRPlusMakerNote",
                    "HDRPMakerNote",
                    "hdrp_makernote",
                    "shot_log_data",
                ),
            ),
    )
