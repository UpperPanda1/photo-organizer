package org.rafee_m.photo.feature.batch.clean

import org.jetbrains.compose.resources.StringResource
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.core.data.CleanFailure
import org.rafee_m.photo.feature.batch.resources.Res
import org.rafee_m.photo.feature.batch.resources.clean_explain_choose
import org.rafee_m.photo.feature.batch.resources.clean_explain_copies
import org.rafee_m.photo.feature.batch.resources.clean_explain_everything
import org.rafee_m.photo.feature.batch.resources.clean_explain_location
import org.rafee_m.photo.feature.batch.resources.clean_explain_none
import org.rafee_m.photo.feature.batch.resources.clean_explain_replace
import org.rafee_m.photo.feature.batch.resources.clean_failure_changed
import org.rafee_m.photo.feature.batch.resources.clean_failure_damaged
import org.rafee_m.photo.feature.batch.resources.clean_failure_name_taken
import org.rafee_m.photo.feature.batch.resources.clean_failure_no_space
import org.rafee_m.photo.feature.batch.resources.clean_failure_not_supported
import org.rafee_m.photo.feature.batch.resources.clean_failure_not_verified
import org.rafee_m.photo.feature.batch.resources.clean_names_new
import org.rafee_m.photo.feature.batch.resources.clean_names_same
import org.rafee_m.photo.feature.batch.resources.clean_place_beside
import org.rafee_m.photo.feature.batch.resources.clean_place_folder
import org.rafee_m.photo.feature.batch.resources.clean_save_copies
import org.rafee_m.photo.feature.batch.resources.clean_save_replace
import org.rafee_m.photo.feature.batch.resources.clean_what_choose
import org.rafee_m.photo.feature.batch.resources.clean_what_everything
import org.rafee_m.photo.feature.batch.resources.clean_what_location
import org.rafee_m.photo.feature.batch.resources.failure_missing
import org.rafee_m.photo.feature.batch.resources.failure_no_storage
import org.rafee_m.photo.feature.batch.resources.failure_not_allowed
import org.rafee_m.photo.feature.batch.resources.kind_camera
import org.rafee_m.photo.feature.batch.resources.kind_camera_summary
import org.rafee_m.photo.feature.batch.resources.kind_date
import org.rafee_m.photo.feature.batch.resources.kind_date_summary
import org.rafee_m.photo.feature.batch.resources.kind_location
import org.rafee_m.photo.feature.batch.resources.kind_location_summary
import org.rafee_m.photo.feature.batch.resources.kind_other
import org.rafee_m.photo.feature.batch.resources.kind_other_summary
import org.rafee_m.photo.feature.batch.resources.kind_people
import org.rafee_m.photo.feature.batch.resources.kind_people_summary
import org.rafee_m.photo.feature.batch.resources.tag_failure_no_room

internal val WhatGoes.label: StringResource
    get() = when (this) {
        WhatGoes.LOCATION -> Res.string.clean_what_location
        WhatGoes.EVERYTHING -> Res.string.clean_what_everything
        WhatGoes.CHOOSE -> Res.string.clean_what_choose
    }

internal val WhatGoes.explanation: StringResource
    get() = when (this) {
        WhatGoes.LOCATION -> Res.string.clean_explain_location
        WhatGoes.EVERYTHING -> Res.string.clean_explain_everything
        WhatGoes.CHOOSE -> Res.string.clean_explain_choose
    }

internal val MetadataKind.label: StringResource
    get() = when (this) {
        MetadataKind.LOCATION -> Res.string.kind_location
        MetadataKind.DATE -> Res.string.kind_date
        MetadataKind.CAMERA -> Res.string.kind_camera
        MetadataKind.PEOPLE -> Res.string.kind_people
        MetadataKind.OTHER -> Res.string.kind_other
    }

internal val MetadataKind.explanation: StringResource
    get() = when (this) {
        MetadataKind.LOCATION -> Res.string.kind_location_summary
        MetadataKind.DATE -> Res.string.kind_date_summary
        MetadataKind.CAMERA -> Res.string.kind_camera_summary
        MetadataKind.PEOPLE -> Res.string.kind_people_summary
        MetadataKind.OTHER -> Res.string.kind_other_summary
    }

internal val SaveAs.label: StringResource
    get() = when (this) {
        SaveAs.COPIES -> Res.string.clean_save_copies
        SaveAs.REPLACE -> Res.string.clean_save_replace
    }

internal val SaveAs?.explanation: StringResource
    get() = when (this) {
        null -> Res.string.clean_explain_none
        SaveAs.COPIES -> Res.string.clean_explain_copies
        SaveAs.REPLACE -> Res.string.clean_explain_replace
    }

internal val CopyPlace.label: StringResource
    get() = when (this) {
        CopyPlace.ONE_FOLDER -> Res.string.clean_place_folder
        CopyPlace.BESIDE -> Res.string.clean_place_beside
    }

internal val CopyNames.label: StringResource
    get() = when (this) {
        CopyNames.SAME -> Res.string.clean_names_same
        CopyNames.NEW -> Res.string.clean_names_new
    }

internal val CleanFailure.label: StringResource
    get() = when (this) {
        CleanFailure.MISSING -> Res.string.failure_missing
        CleanFailure.CHANGED -> Res.string.clean_failure_changed
        CleanFailure.NOT_SUPPORTED -> Res.string.clean_failure_not_supported
        CleanFailure.DAMAGED -> Res.string.clean_failure_damaged
        CleanFailure.NO_ROOM -> Res.string.tag_failure_no_room
        CleanFailure.NOT_VERIFIED -> Res.string.clean_failure_not_verified
        CleanFailure.NAME_TAKEN -> Res.string.clean_failure_name_taken
        CleanFailure.NOT_ALLOWED -> Res.string.failure_not_allowed
        CleanFailure.NO_SPACE -> Res.string.clean_failure_no_space
        CleanFailure.NO_STORAGE -> Res.string.failure_no_storage
    }

/** Where Android mounts the phone's storage and each card, which says nothing to the user. */
private val StoragePrefix = Regex("""^/storage/(emulated/\d+|[^/]+)/""")

/** [path] as the user knows it: "Pictures/Cleaned". */
internal fun folderLabel(path: String): String = path.replace(StoragePrefix, "")
