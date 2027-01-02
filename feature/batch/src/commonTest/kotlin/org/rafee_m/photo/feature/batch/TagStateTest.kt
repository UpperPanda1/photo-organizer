package org.rafee_m.photo.feature.batch

import org.rafee_m.photo.core.batch.RenameFile
import org.rafee_m.photo.core.batch.metadata.NotTaggable
import org.rafee_m.photo.core.batch.metadata.TagLook
import org.rafee_m.photo.core.batch.metadata.tagKey
import org.rafee_m.photo.feature.batch.tags.PickedPhotos
import org.rafee_m.photo.feature.batch.tags.TagChip
import org.rafee_m.photo.feature.batch.tags.TagForm
import org.rafee_m.photo.feature.batch.tags.TagMark
import org.rafee_m.photo.feature.batch.tags.TagState
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TagStateTest {
    private fun state(vararg tags: List<String>, form: TagForm = TagForm()): TagState {
        val photos = tags.indices.map { RenameFile("/sd/$it.jpg", 1, 0) }
        return TagState(form, PickedPhotos(photos, photos.map { it.path }.zip(tags.map { TagLook(it) }).toMap()))
    }

    private fun TagState.leavingOut(photos: Set<String>) = copy(picked = picked.copy(leftOut = photos))

    private fun TagState.labels() = chips.map { it.label }

    private fun TagState.tap(tag: String) = copy(form = form!!.tapped(chips.first { it.label == tag }))

    @Test
    fun theMostUsedTagsComeFirstAndATapMovesNone() {
        var state = state(listOf("b", "a"), listOf("c", "b"), listOf("b"))
        assertEquals(listOf("b", "a", "c"), state.labels())
        for (tag in listOf("c", "a", "b", "c", "a")) {
            state = state.tap(tag)
            assertEquals(listOf("b", "a", "c"), state.labels())
        }
        // Nor does leaving out the photo that made one of them frequent.
        state = state(listOf("a", "b"), listOf("b"), listOf("a"), listOf("b"))
        assertEquals(listOf("b", "a"), state.leavingOut(setOf("/sd/1.jpg", "/sd/3.jpg")).labels())
        // Nor a tag to be added, when the only photo that has it is left out.
        val added = state(listOf("a", "b"), listOf("a")).tap("b").leavingOut(setOf("/sd/0.jpg"))
        assertEquals(listOf(TagChip("a", 1, TagMark.ON_ALL), TagChip("b", 0, TagMark.ADDED)), added.chips)
    }

    @Test
    fun aTagIsSpelledAsMostPhotosDo() {
        val state = state(listOf("beach"), listOf("Beach"), listOf("Beach"), form = TagForm(typed = "BEACH"))
        assertEquals(listOf(TagChip("Beach", 3, TagMark.ON_ALL)), state.chips)
        assertEquals("Beach", state.spelled("bEACH"))
        assertEquals("new", state.spelled("new"))
        assertEquals(listOf("Beach"), state.edit.add)
        assertTrue(state.affected.isEmpty())
    }

    @Test
    fun typingATagThatWasToGoKeepsIt() {
        val removed = state(listOf("Mum"), emptyList()).tap("Mum").tap("Mum")
        assertEquals(TagMark.REMOVED, removed.chips.single().mark)
        val typed = removed.copy(form = removed.form!!.copy(typed = "mum"))
        assertEquals(listOf("/sd/1.jpg"), typed.affected.map { it.path })
        assertEquals(TagMark.ADDED, typed.chips.single().mark)
        // A tap on it means the tag, not the letters in the field.
        val tapped = typed.tap("Mum")
        assertEquals(TagMark.REMOVED, tapped.chips.single().mark)
        assertEquals("", tapped.form!!.typed)
        assertEquals(TagMark.ADDED, removed.copy(form = removed.form!!.adding(listOf("mum"))).chips.single().mark)
    }

    @Test
    fun aTagOnlyTypedIsGoneWithATap() {
        val state = state(listOf("a"), form = TagForm().adding(listOf("Trip")))
        assertEquals(listOf(TagChip("Trip", 0, TagMark.ADDED), TagChip("a", 1, TagMark.ON_ALL)), state.chips)
        assertEquals(listOf("a"), state.tap("Trip").labels())
        assertFalse(state.tap("Trip").hasChoice)
    }

    /** Added to the only photo without it, which is then left out: there is nothing to do any more. */
    @Test
    fun whatIsLeftOutChangesWhatATagIs() {
        val state = state(listOf("a"), emptyList()).tap("a")
        assertEquals(TagMark.ADDED, state.chips.single().mark)
        val without = state.leavingOut(setOf("/sd/1.jpg"))
        assertEquals(TagMark.ON_ALL, without.chips.single().mark)
        assertFalse(without.canStart)
        assertTrue(state.leavingOut(setOf("/sd/0.jpg")).canStart)
    }

    @Test
    fun filesWithoutTagsOfTheirOwnDoNotCount() {
        val state = state(listOf("a"), emptyList()).let {
            val looks = it.picked.looks + ("/sd/1.jpg" to TagLook(emptyList(), NotTaggable.NOT_SUPPORTED))
            it.copy(picked = it.picked.copy(looks = looks))
        }
        assertEquals(TagMark.ON_ALL, state.chips.single().mark)
        assertEquals(1, state.picked.notTaggable)
        assertEquals(1, state.picked.chosen.size)
    }

    @Test
    fun suggestionsLeaveOutWhatIsShownAndFollowTheTyping() {
        val before = listOf("Oslo", "beach", "Garden") + (1..30).map { "tag $it" }
        val state = state(listOf("Beach"), form = TagForm(add = listOf("garden")))
        assertEquals(listOf("Oslo") + (1..11).map { "tag $it" }, state.suggestions(before))
        assertEquals(listOf("tag 30"), state.copy(form = TagForm(typed = "x, G 30")).suggestions(before))
    }

    private val words = listOf("Mum", "mum", "Dad", "Trip", "Beach", "beach")

    /** One more thing a user can do. */
    private fun TagState.choosing(random: Random): TagState = when (random.nextInt(5)) {
        0 -> copy(form = form!!.adding(listOf(words.random(random)).map(::spelled)))
        1 -> leavingOut(setOf("/sd/${random.nextInt(6)}.jpg"))
        2 -> copy(form = form!!.copy(typed = List(random.nextInt(3)) { words.random(random) }.joinToString()))
        else -> chips.randomOrNull(random)?.let { tap(it.label) } ?: this
    }

    /** Whatever is tapped, added and left out: each chip says what becomes of its tag on every photo. */
    @Test
    fun theScreenSaysWhatHappensWhateverIsChosen() {
        val random = Random(20270102)
        repeat(RUNS) { run ->
            val tags = List(random.nextInt(1, 6)) {
                words.filter { random.nextInt(3) == 0 }.distinctBy { it.tagKey() }
            }
            var state = state(*tags.toTypedArray())
            repeat(random.nextInt(1, 10)) {
                state = state.choosing(random)
            }
            // What is only typed has no chip yet; every other tag that comes or goes has one that says so.
            val said = state.chips.filter { it.mark == TagMark.ADDED || it.mark == TagMark.REMOVED }
                .mapTo(HashSet()) { it.label.tagKey() } + state.form!!.typed.split(", ").map { it.tagKey() }
            state.affected.mapNotNull(state::changeOf).flatMap { it.added + it.removed }
                .forEach { assertTrue(it.tagKey() in said, "run $run: $it") }
            for (chip in state.chips) {
                val key = chip.label.tagKey()
                for (photo in state.picked.chosen) {
                    val has = state.picked.looks.getValue(photo.path).tags.any { it.tagKey() == key }
                    val will = state.changeOf(photo)?.all?.any { it.tagKey() == key } ?: has
                    val expected = when (chip.mark) {
                        TagMark.ON_ALL, TagMark.ADDED -> true
                        TagMark.REMOVED -> false
                        TagMark.ON_SOME -> has
                    }
                    assertEquals(expected, will, "run $run: $chip on ${photo.path}")
                }
            }
            assertEquals(state.picked.chosen.filter { state.changeOf(it) != null }, state.affected)
        }
    }

    private companion object {
        const val RUNS = 2_000
    }
}
