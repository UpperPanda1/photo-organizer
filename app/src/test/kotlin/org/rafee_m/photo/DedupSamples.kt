package org.rafee_m.photo

import org.rafee_m.photo.core.data.DedupSessionInfo
import org.rafee_m.photo.core.dedup.MediaFile
import org.rafee_m.photo.core.dedup.SetKind
import org.rafee_m.photo.core.dedup.SimilarityLevel
import org.rafee_m.photo.core.session.MediaType
import org.rafee_m.photo.feature.dedup.results.MarkState
import org.rafee_m.photo.feature.dedup.results.MemberUi
import org.rafee_m.photo.feature.dedup.results.Results
import org.rafee_m.photo.feature.dedup.results.SetUi

/** Hand-made Find Duplicates data for screen tests and screenshots (files do not exist: thumbnails stay blank). */
internal object DedupSamples {
    private const val DAY = 1_741_975_331_000L // 14 Mar 2025

    fun member(path: String, state: MarkState, keeper: Boolean = false, size: Long = 3_000_000, taken: Long? = DAY) =
        MemberUi(
            file = MediaFile(path, size, DAY, taken, 4000, 3000),
            state = state,
            isKeeper = keeper,
            identicalToKeeper = false,
            editedCopy = false,
            distance = if (keeper) 0 else 4,
            sharpness = null,
            canDelete = !keeper,
            suggested = state == MarkState.SUGGESTED,
        )

    val exact = SetUi(
        key = "/sd/DCIM/Camera/IMG_1.jpg",
        kind = SetKind.EXACT,
        members = listOf(
            member("/sd/DCIM/Camera/IMG_1.jpg", MarkState.KEEP, keeper = true),
            member("/sd/WhatsApp/Media/IMG_1.jpg", MarkState.DELETE),
            member("/sd/Download/IMG_1.jpg", MarkState.DELETE),
        ),
        markedBytes = 6_000_000,
        possibleBytes = 6_000_000,
    )

    val similar = SetUi(
        key = "/sd/DCIM/Camera/IMG_2.jpg",
        kind = SetKind.SIMILAR,
        members = listOf(
            member("/sd/DCIM/Camera/IMG_2.jpg", MarkState.KEEP, keeper = true),
            member("/sd/WhatsApp/Sent/IMG-2.jpg", MarkState.SUGGESTED, size = 400_000, taken = null),
            member("/sd/Download/IMG-2.jpg", MarkState.SUGGESTED, size = 200_000, taken = null),
        ),
        markedBytes = 0,
        possibleBytes = 600_000,
    )

    val scene = SetUi(
        key = "/sd/DCIM/Camera/IMG_3.jpg",
        kind = SetKind.SCENE,
        members = (0 until 6).map { i ->
            member(
                "/sd/DCIM/Camera/IMG_3_$i.jpg",
                if (i == 0) MarkState.KEEP else MarkState.SUGGESTED,
                keeper = i == 0,
                taken = DAY + i * 400
            )
        },
        markedBytes = 0,
        possibleBytes = 15_000_000,
    )

    fun results(filter: SetKind? = null, sets: List<SetUi> = listOf(exact, similar, scene)) = Results(
        name = "Camera +1",
        checked = 4812,
        unreadable = 0,
        sets = sets.filter { filter == null || it.kind == filter },
        counts = sets.groupingBy { it.kind }.eachCount(),
        filter = filter,
        level = SimilarityLevel.CLOSE,
        similarOn = true,
        markedCount = 2,
        markedBytes = 6_000_000,
        openSuggestions = 7,
        markedSuggestions = 0,
    )

    fun session(id: Long, name: String, scanned: Boolean, sets: Int = 0, bytes: Long = 0) = DedupSessionInfo(
        id = id,
        name = name,
        sources = listOf("/sd/DCIM/Camera", "/sd/WhatsApp"),
        mediaTypes = setOf(MediaType.PHOTO),
        createdAt = DAY,
        updatedAt = DAY,
        scannedAt = if (scanned) DAY else null,
        setCount = sets,
        freeableBytes = bytes,
    )
}
