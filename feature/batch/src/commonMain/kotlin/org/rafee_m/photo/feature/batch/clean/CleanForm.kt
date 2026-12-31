package org.rafee_m.photo.feature.batch.clean

import org.rafee_m.photo.core.batch.OrderBy
import org.rafee_m.photo.core.batch.RenameOrder
import org.rafee_m.photo.core.batch.metadata.CleanChoice
import org.rafee_m.photo.core.batch.metadata.MetadataKind
import org.rafee_m.photo.feature.batch.rename.RenameForm

/** The three ways to say what goes. */
enum class WhatGoes { LOCATION, EVERYTHING, CHOOSE }

enum class SaveAs { COPIES, REPLACE }

enum class CopyPlace { ONE_FOLDER, BESIDE }

enum class CopyNames { SAME, NEW }

/** Added to a copy that lies beside its original and would else have the same name. */
const val COPY_SUFFIX = "_clean"

/** Every choice on the screen. */
data class CleanForm(
    val what: WhatGoes = WhatGoes.EVERYTHING,
    /** For [WhatGoes.CHOOSE]. */
    val kinds: Set<MetadataKind> = setOf(MetadataKind.LOCATION, MetadataKind.CAMERA, MetadataKind.PEOPLE),
    val hiddenVideo: Boolean = false,
    /** Null until the user says so, each time anew: originals are never replaced by habit. */
    val saveAs: SaveAs? = null,
    val place: CopyPlace = CopyPlace.ONE_FOLDER,
    val folder: String,
    val names: CopyNames = CopyNames.SAME,
    val keepDate: Boolean = true,
) {
    val choice: CleanChoice
        get() = when (what) {
            WhatGoes.LOCATION -> CleanChoice.LocationOnly
            WhatGoes.EVERYTHING -> CleanChoice.Everything
            WhatGoes.CHOOSE -> CleanChoice(kinds, hiddenVideo)
        }

    /** Where the copy of a photo in [folder] goes. */
    fun targetOf(folder: String): String = if (place == CopyPlace.BESIDE) folder else this.folder

    /** What the copies are named by: [new], or the old name. By name, which no photo has to be opened for. */
    fun namesBy(new: RenameForm): RenameForm = when {
        names == CopyNames.NEW -> new
        place == CopyPlace.BESIDE -> RenameForm("{name}$COPY_SUFFIX", order = RenameOrder(OrderBy.NAME))
        else -> RenameForm("{name}", order = RenameOrder(OrderBy.NAME))
    }
}

/** The names a first "New names" starts from: they tell neither the date nor the camera, as most old names do. */
internal val FirstCopyNames = RenameForm("Photo_{number}")
