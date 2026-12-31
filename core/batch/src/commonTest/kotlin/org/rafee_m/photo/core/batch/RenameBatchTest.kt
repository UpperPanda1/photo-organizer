package org.rafee_m.photo.core.batch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RenameBatchTest {
    private val number = rule("Trip {number}")

    // Order and numbers

    @Test
    fun theOrderDecidesTheNumbers() {
        val files = listOf(
            photo("IMG_10.jpg", at = 1, modified = 9_000, size = 5),
            photo("IMG_9.jpg", at = 2, modified = 7_000, size = 7),
            photo("IMG_100.jpg", at = 0, modified = 8_000, size = 6),
        )
        fun order(by: OrderBy, ascending: Boolean = true) =
            batch(files).plan(number.copy(order = RenameOrder(by, ascending))).items.map { it.file.name }

        assertEquals(listOf("IMG_100.jpg", "IMG_10.jpg", "IMG_9.jpg"), order(OrderBy.DATE))
        assertEquals(listOf("IMG_9.jpg", "IMG_10.jpg", "IMG_100.jpg"), order(OrderBy.DATE, ascending = false))
        assertEquals(listOf("IMG_9.jpg", "IMG_10.jpg", "IMG_100.jpg"), order(OrderBy.NAME))
        assertEquals(listOf("IMG_9.jpg", "IMG_100.jpg", "IMG_10.jpg"), order(OrderBy.MODIFIED))
        assertEquals(listOf("IMG_10.jpg", "IMG_100.jpg", "IMG_9.jpg"), order(OrderBy.SIZE))
    }

    @Test
    fun aBurstIsOrderedByMillisecondsThenByName() {
        val files = listOf(
            photo("c.jpg").copy(takenMillis = 1_000),
            photo("b10.jpg").copy(takenMillis = 1_500),
            photo("b9.jpg").copy(takenMillis = 1_500),
            photo("a.jpg").copy(takenMillis = 1_900),
        )
        val expected = listOf("c.jpg", "b9.jpg", "b10.jpg", "a.jpg")
        assertEquals(expected, batch(files).plan(number).items.map { it.file.name })
        assertEquals(expected, batch(files.reversed()).plan(number).items.map { it.file.name })
    }

    @Test
    fun aPhotoWithoutADateTakenIsOrderedByItsModifiedDate() {
        val files = listOf(photo("a.jpg", at = 5), photo("b.jpg", at = null, modified = 3_000), photo("c.jpg", at = 1))
        assertEquals(listOf("c.jpg", "b.jpg", "a.jpg"), batch(files).plan(number).items.map { it.file.name })
    }

    /** Folders in natural order whatever the direction; without it, photos of all folders are mixed by date. */
    @Test
    fun foldersCanBeNumberedOneAfterTheOther() {
        val files = listOf(
            photo("c.jpg", at = 1, dir = "/sd/Day 10"),
            photo("b.jpg", at = 0, dir = "/sd/Day 2"),
            photo("a.jpg", at = 2, dir = "/sd/Day 2"),
        )
        fun order(order: RenameOrder) = batch(files).plan(number.copy(order = order)).items.map { it.file.name }

        assertEquals(listOf("b.jpg", "c.jpg", "a.jpg"), order(RenameOrder()))
        assertEquals(listOf("b.jpg", "a.jpg", "c.jpg"), order(RenameOrder(byFolder = true)))
        assertEquals(listOf("a.jpg", "b.jpg", "c.jpg"), order(RenameOrder(ascending = false, byFolder = true)))
    }

    /** Its place, and so its number, comes from a date the user may not expect. */
    @Test
    fun aPhotoPlacedByItsModifiedDateIsPointedOut() {
        val files = listOf(photo("a.jpg", at = 1), photo("b.jpg", at = null))
        fun notes(rule: RenameRule) = batch(files).plan(rule).items.associate { it.file.name to it.notes }
        val pointedOut = mapOf("b.jpg" to setOf(RenameNote.PLACED_BY_MODIFIED), "a.jpg" to emptySet())

        assertEquals(pointedOut, notes(number))
        val byName = number.copy(order = RenameOrder(OrderBy.NAME))
        assertEquals(setOf(emptySet()), notes(byName).values.toSet())
        assertEquals(pointedOut, notes(byName.copy(restart = NumberRestart.DAY)), "the day decides its number")
        assertEquals(setOf(emptySet()), notes(rule("{name} x")).values.toSet(), "no number, no place")
        assertEquals(setOf(RenameNote.MODIFIED_DATE_USED), notes(rule("{date}{number}"))["b.jpg"], "said once")
    }

    @Test
    fun theBatchDecidesTheDigits() {
        val hundred = (1..100).map { photo("$it.jpg", at = it) }
        assertEquals("Trip 001.jpg", names(number, hundred).first())
        assertEquals("Trip 100.jpg", names(number, hundred).last())
        assertEquals("Trip 01.jpg", names(number, hundred.take(99)).first())
        // Written with fewer digits than needed: it grows rather than repeats.
        assertEquals(listOf("99.jpg", "100.jpg"), names(rule("{number:99}"), hundred.take(2)))
    }

    /** "Trip 1" to "Trip 9" plus a file already called "Trip 5": ten numbers, so two digits. */
    @Test
    fun numbersInUseArePassedOverAndCountForTheDigits() {
        val nine = (1..9).map { photo("$it.jpg", at = it) }
        val others = listOf("Trip 05.jpg", "trip 07.MP4", "Trip 3.txt")
        assertEquals(
            listOf("01", "02", "03", "04", "06", "08", "09", "10", "11").map { "Trip $it.jpg" },
            names(number, nine, others + "Trip 5.jpg"),
        )
    }

    @Test
    fun aSecondBatchGoesOnAfterTheFirst() {
        val existing = (1..50).map { "Trip ${it.toString().padStart(3, '0')}.jpg" }
        val names = names(rule("Trip {number:001}"), listOf(photo("a.jpg", 1), photo("b.jpg", 2)), existing)
        assertEquals(listOf("Trip 051.jpg", "Trip 052.jpg"), names)
    }

    @Test
    fun numbersStartAgainPerFolderDayOrMonth() {
        val day = 24 * 3_600
        val files = listOf(
            photo("a.jpg", 1),
            photo("b.jpg", 2, dir = "/sd/Cats"),
            photo("c.jpg", 3),
            photo("d.jpg", day),
            photo("e.jpg", 10 * day),
        )
        fun numbers(restart: NumberRestart) = names(rule("{folder} {date} {number}").copy(restart = restart), files)
            .map { it.substringAfterLast(' ').removeSuffix(".jpg") }

        assertEquals(listOf("1", "2", "3", "4", "5"), numbers(NumberRestart.NEVER))
        assertEquals(listOf("1", "1", "2", "3", "4"), numbers(NumberRestart.FOLDER))
        assertEquals(listOf("1", "2", "3", "1", "1"), numbers(NumberRestart.DAY))
        assertEquals(listOf("1", "2", "3", "4", "1"), numbers(NumberRestart.MONTH))
    }

    /** Without the day in the name, the second day cannot start at 1 again: it goes on with the next free number. */
    @Test
    fun aRestartNeverRepeatsAName() {
        val files = listOf(photo("a.jpg", 1), photo("b.jpg", 2), photo("c.jpg", 24 * 3_600))
        assertEquals(
            listOf("Trip 1.jpg", "Trip 2.jpg", "Trip 3.jpg"),
            names(number.copy(restart = NumberRestart.DAY), files),
        )
    }

    // Same names

    @Test
    fun photosOfTheSameSecondAreToldApart() {
        val files = listOf(photo("a.jpg"), photo("b.jpg"), photo("c.jpg"), photo("d.jpg", at = 1))
        val stamp = rule("{date}_{time}")
        assertEquals(
            listOf("20250220_141503.jpg", "20250220_141503_2.jpg", "20250220_141503_3.jpg", "20250220_141504.jpg"),
            names(stamp, files),
        )
        assertEquals("20250220_141503 (2).jpg", names(stamp.copy(sameName = SameNameStyle.BRACKETS), files)[1])
        assertEquals(
            listOf(emptySet(), setOf(RenameNote.SAME_NAME), setOf(RenameNote.SAME_NAME), emptySet()),
            batch(files).plan(stamp).items.map { it.notes },
        )
    }

    /** "x_2" is asked for by a photo of its own, so the second "x" must not take it. */
    @Test
    fun anAddedNumberNeverTakesANameAnotherPhotoGets() {
        val files = listOf(photo("1x.jpg"), photo("2x.jpg"), photo("3x_2.jpg"))
        assertEquals(
            mapOf("1x.jpg" to "x.jpg", "2x.jpg" to "x_3.jpg", "3x_2.jpg" to "x_2.jpg"),
            renames(rule("{name:2-}"), files),
        )
    }

    @Test
    fun filesOutsideTheBatchKeepTheirNames() {
        val trip = rule("Trip")
        assertEquals(listOf("Trip_2.jpg"), names(trip, listOf(photo("a.jpg")), listOf("Trip.jpg")))
        assertEquals(listOf("Trip_2.jpg"), names(trip, listOf(photo("a.jpg")), listOf("TRIP.JPG")), "letter case")
        assertEquals(listOf("Trip_2.jpg"), names(trip, listOf(photo("a.jpg")), listOf("Trip.mp4")), "not a false pair")
        assertEquals(listOf("Trip_3.jpg"), names(trip, listOf(photo("a.jpg")), listOf("Trip.jpg", "Trip_2.png")))
        assertEquals(listOf("Trip.jpg"), names(trip, listOf(photo("a.jpg")), listOf("/sd/Cats/Trip.jpg")), "elsewhere")
    }

    /** Last first, "x_3" would take "x_2" and the other way round, again each time the rename is repeated. */
    @Test
    fun photosAlreadyNamedThisWayKeepTheirNames() {
        val files = listOf(photo("x.jpg", 1), photo("x_2.jpg", 2), photo("x_3.jpg", 3), photo("x_7.jpg", 4))
        val lastFirst = rule("x").copy(order = RenameOrder(ascending = false))
        assertEquals(0, batch(files).plan(lastFirst).renamed)
        assertEquals("x_4.jpg", renames(lastFirst, files + photo("new.jpg", 5))["new.jpg"])
    }

    /** A name given up in this batch can be used by another photo of it. */
    @Test
    fun namesCanBeSwapped() {
        val files = listOf(photo("2.jpg", at = 1), photo("1.jpg", at = 2))
        assertEquals(mapOf("2.jpg" to "1.jpg", "1.jpg" to "2.jpg"), renames(rule("{number}"), files))
    }

    @Test
    fun aPhotoThatKeepsItsNameIsInTheWayOfTheOthers() {
        val rule = rule("{date}").copy(noDate = NoDate.LEAVE_OUT)
        val plan = batch(listOf(photo("20250220.jpg", at = null), photo("b.jpg"))).plan(rule)
        assertEquals(listOf("20250220.jpg", "20250220_2.jpg"), plan.items.map { it.newName }.sorted())
        assertEquals(setOf(RenameNote.NO_DATE), plan.items.single { it.file.name == "20250220.jpg" }.notes)
        assertEquals(1, plan.renamed)
    }

    // What a name can be

    @Test
    fun aPhotoThatWouldHaveNoNameKeepsItsOwn() {
        val rule = rule("{name}").copy(replacements = listOf(Replacement("IMG", "")))
        val files = listOf(photo("IMG.jpg"), photo("IMG_1.jpg"))
        val plan = batch(files).plan(rule)
        assertEquals(mapOf("IMG.jpg" to "IMG.jpg", "IMG_1.jpg" to "_1.jpg"), renames(rule, files))
        assertEquals(setOf(RenameNote.EMPTY_NAME), plan.items.single { it.file.name == "IMG.jpg" }.notes)
    }

    @Test
    fun namesAreMadeSafeForAndroid() {
        val odd = photo("a.jpg").copy(camera = "NIKON Z 6/2")
        assertEquals("NIKON Z 6_2.jpg", names(rule("{camera}"), listOf(odd)).single())
        assertEquals("hidden.jpg", names(rule(".hidden "), listOf(odd)).single(), "a leading dot would hide the photo")
        val dots = rule("{name}").copy(replacements = listOf(Replacement("a", "..")))
        assertEquals("a.jpg", names(dots, listOf(odd)).single(), "nothing left")
    }

    /** 255 bytes, not characters; the number that tells photos apart is never cut, nor is an emoji split. */
    @Test
    fun longNamesAreCutButStayDifferent() {
        val files = listOf(photo("a.jpg", 1), photo("b.jpg", 2))
        for (long in listOf("x".repeat(300), "é".repeat(200), "🌊".repeat(70))) {
            for (text in listOf("$long {number:001}", long, "{number}$long")) {
                val plan = batch(files).plan(rule(text))
                val names = plan.items.map { it.newName }
                assertEquals(2, names.toSet().size, text)
                names.forEach {
                    assertTrue(it.encodeToByteArray().size in 245..255, "${it.encodeToByteArray().size}: $it")
                    assertEquals(it, it.encodeToByteArray().decodeToString(), "half an emoji does not survive this")
                }
                assertTrue(plan.items.all { RenameNote.SHORTENED in it.notes }, text)
            }
        }
    }

    @Test
    fun theDateIsTheCamerasClock() {
        val abroad = photo("a.jpg").copy(takenTime = PhotoTime(2025, 2, 21, 3, 0, 0))
        assertEquals("20250221_030000.jpg", names(rule("{date}_{time}"), listOf(abroad)).single())
    }

    @Test
    fun aModifiedDateInTheNameIsPointedOut() {
        val plan = batch(listOf(photo("a.jpg", at = null, modified = 2_000))).plan(rule("{time}"))
        assertEquals("141505.jpg", plan.items.single().newName)
        assertEquals(setOf(RenameNote.MODIFIED_DATE_USED), plan.items.single().notes)
        assertEquals(emptySet(), batch(listOf(photo("a.jpg", at = null))).plan(rule("x")).items.single().notes)
    }

    /** Opening thousands of photos takes a while: only when the new names or their order depend on it. */
    @Test
    fun photosAreReadOnlyWhenTheRuleNeedsIt() {
        val dated = photo("a.jpg")
        val undated = photo("b.jpg", at = null)
        fun needs(rule: RenameRule) = listOf(dated, undated).map(rule::needsCameraData)
        val byName = RenameOrder(OrderBy.NAME)

        assertEquals(listOf(true, true), needs(rule("{date}").copy(order = byName)), "the camera's own clock")
        assertEquals(listOf(true, true), needs(rule("{camera}").copy(order = byName)))
        assertEquals(listOf(false, true), needs(number), "ordered by a date the index may not have")
        assertEquals(listOf(false, false), needs(number.copy(order = byName)))
        assertEquals(listOf(true, true), needs(number.copy(order = byName, restart = NumberRestart.DAY)))
        assertEquals(listOf(false, false), needs(number.copy(order = byName, restart = NumberRestart.FOLDER)))
        assertEquals(false, rule("{date}").needsCameraData(photo("clip.mp4")), "videos have no such data")
    }

    // Pairs

    @Test
    fun aPhotoItsRawFileAndItsVideoShareOneNumber() {
        val files = listOf(
            photo("IMG_1.JPG", 1),
            photo("IMG_1.dng", 1),
            photo("IMG_2.heic", 2),
            photo("IMG_2.MOV", 3),
            photo("z.jpg", 4),
        )
        assertEquals(
            mapOf(
                "IMG_1.JPG" to "Trip 1.JPG",
                "IMG_1.dng" to "Trip 1.dng",
                "IMG_2.heic" to "Trip 2.heic",
                "IMG_2.MOV" to "Trip 2.MOV",
                "z.jpg" to "Trip 3.jpg",
            ),
            renames(number, files),
        )
        val pixel = listOf(photo("PXL_1.RAW-01.COVER.jpg"), photo("PXL_1.RAW-02.ORIGINAL.dng"))
        assertEquals(setOf("Trip 1.jpg", "Trip 1.dng"), names(number, pixel).toSet())
    }

    @Test
    fun unrelatedFilesOfTheSameNameGetTheirOwnNumbers() {
        fun numbers(vararg files: RenameFile) = names(number, files.toList()).map(::stemOf).toSet().size
        val year = 365 * 24 * 3_600
        assertEquals(2, numbers(photo("1.jpg", null), photo("1.png", null)))
        assertEquals(2, numbers(photo("1.jpg", 0), photo("1.png", 60)))
        assertEquals(1, numbers(photo("1.jpg", 0), photo("1.heic", 1)), "a camera saving two formats")
        assertEquals(2, numbers(photo("1.jpg", 0), photo("1.dng", year)))
        assertEquals(2, numbers(photo("1.jpg"), photo("1.dng", dir = "/sd/Raw")))
    }

    @Test
    fun filesNoScreenShowsFollowTheirPhoto() {
        val others = listOf("IMG_1.jpg.xmp", "IMG_1.xmp", "IMG_1.NEF", "IMG_1.jpg.json", "IMG_10.xmp", "notes.txt")
        val item = batch(listOf(photo("IMG_1.jpg")), others).plan(rule("Trip")).items.single()
        assertEquals(
            mapOf(
                "IMG_1.jpg.xmp" to "Trip.jpg.xmp",
                "IMG_1.xmp" to "Trip.xmp",
                "IMG_1.NEF" to "Trip.NEF",
                "IMG_1.jpg.json" to "Trip.jpg.json",
            ),
            item.followers.toMap(),
        )
    }

    @Test
    fun aFollowerNeedsAFreeNameToo() {
        val others = listOf("a.jpg.xmp", "Trip.jpg.xmp")
        val item = batch(listOf(photo("a.jpg")), others).plan(rule("Trip")).items.single()
        assertEquals("Trip_2.jpg", item.newName)
        assertEquals(listOf("a.jpg.xmp" to "Trip_2.jpg.xmp"), item.followers)
    }

    @Test
    fun aHalfLeftBehindIsPointedOutAndDoesNotForceANumber() {
        val item = batch(listOf(photo("IMG_1.jpg")), listOf("IMG_1.dng")).plan(rule("{name}")).items.single()
        assertEquals("IMG_1.jpg", item.newName)
        assertEquals(setOf(RenameNote.PARTNER_NOT_SELECTED), item.notes)
    }

    /** "/storage/emulated/0" is where the internal storage is, not a folder the user knows as "0". */
    @Test
    fun aPhotoDirectlyOnTheStorageHasNoFolderName() {
        val folders = mapOf(
            "/storage/emulated/0" to "Trip.jpg",
            "/storage/1A2B-3C4D" to "Trip.jpg",
            "/storage/emulated/0/DCIM" to "Trip_DCIM.jpg",
            "/storage/1A2B-3C4D/2024" to "Trip_2024.jpg",
        )
        folders.forEach { (folder, name) ->
            val item = batch(listOf(photo("a.jpg", dir = folder))).plan(rule("Trip_{folder}")).items.single()
            assertEquals(name, item.newName, folder)
            assertEquals(name == "Trip.jpg", RenameNote.VALUE_MISSING in item.notes, folder)
        }
    }

    // Photos left out

    @Test
    fun aPhotoLeftOutTakesNoNumberAndNobodyGetsItsName() {
        val files = listOf(photo("a.jpg", at = 1), photo("Trip 2.jpg", at = 2), photo("c.jpg", at = 3))
        val items = batch(files).plan(number, leftOut = setOf("$DIR/Trip 2.jpg")).items
        assertEquals(listOf("Trip 1.jpg", "Trip 2.jpg", "Trip 3.jpg"), items.map { it.newName })
        assertEquals(listOf(false, true, false), items.map { it.leftOut }, "it stays in its place in the list")
        val without = batch(files).plan(number, leftOut = setOf("$DIR/a.jpg"))
        assertEquals(listOf("a.jpg", "Trip 1.jpg", "Trip 2.jpg"), without.items.map { it.newName })
        assertEquals(2, without.renamed)
    }

    /** Whichever half is tapped: the raw file or the edits of a photo must not get another name than the photo. */
    @Test
    fun whatBelongsToAPhotoIsLeftOutWithIt() {
        val files = listOf(photo("a.jpg", at = 1), photo("a.dng", at = 1), photo("b.jpg", at = 2))
        val batch = batch(files, others = listOf("a.xmp"))
        for (half in listOf("$DIR/a.jpg", "$DIR/a.dng")) {
            val plan = batch.plan(number, leftOut = setOf(half))
            assertEquals(setOf("a.jpg", "a.dng"), plan.items.filter { it.leftOut }.map { it.newName }.toSet())
            assertEquals(listOf(RenameStep("$DIR/b.jpg", "$DIR/Trip 1.jpg")), batch.steps(plan, "t"))
            assertEquals(setOf("$DIR/a.jpg", "$DIR/a.dng"), batch.togetherWith(half))
        }
        assertEquals(emptyList(), batch.steps(batch.plan(number, files.map { it.path }.toSet()), "t"))
    }

    /** What would be worth a look when it were renamed is of no interest now. */
    @Test
    fun aPhotoLeftOutHasNothingToCheck() {
        val undated = photo("a.jpg", at = null)
        assertEquals(emptySet(), batch(listOf(undated)).plan(rule("{date}"), setOf(undated.path)).items.single().notes)
    }

    @Test
    fun anEmptyBatchIsAnEmptyPlan() = assertEquals(0, batch(emptyList()).plan(number).renamed)
}
