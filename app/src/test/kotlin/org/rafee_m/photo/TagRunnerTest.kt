package org.rafee_m.photo

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.rafee_m.photo.core.batch.metadata.TagEdit
import org.rafee_m.photo.feature.batch.tags.TagRun
import org.rafee_m.photo.feature.batch.tags.TagRunner
import java.io.File

/** Runs that are stopped, gone on with and taken back, on real files. */
@RunWith(AndroidJUnit4::class)
class TagRunnerTest {
    private val batch = BatchFixture()
    private val runner = TagRunner(batch.deps.tags.tagger, CoroutineScope(Dispatchers.Unconfined))

    @After
    fun tearDown() = batch.close()

    private inline fun <reified T : TagRun.Ended> ended(): T = runBlocking {
        withTimeout(10_000) { runner.state.first { it is T } } as T
    }

    private fun tag(vararg files: File, tag: String = "Trip"): TagRun.Finished {
        runner.start(files.map(batch::listed), TagEdit(listOf(tag)), keepDate = true)
        return ended()
    }

    private fun undo(): TagRun.Undone {
        runner.undo()
        return ended()
    }

    private fun tagsOf(file: File) = runBlocking { batch.metadata.tags(listOf(batch.listed(file))) }.single().tags

    @Test
    fun aStoppedRunSaysWhatIsLeft() {
        val (a, b, c) = batch.metadataPhotos("a.jpg", "b.jpg", "c.jpg")
        batch.metadata.beforeTag = { if (it.name == "b.jpg") runner.stop() }
        val run = tag(a, b, c)
        assertTrue(run.wasStopped)
        assertEquals(2, run.done)
        assertEquals(setOf(c.path), run.rest)
        runner.goOn()
        assertEquals(TagRun.Idle(open = 2), runner.state.value)
    }

    /** Changed twice, and the undo stopped between the two: it is not yet as it was, and a second undo ends it. */
    @Test
    fun anUndoThatWasStoppedIsGoneOnWith() {
        val (a) = batch.metadataPhotos("a.jpg")
        val before = a.readBytes()
        tag(a)
        runner.goOn()
        val second = tag(a, tag = "Beach")
        assertEquals(1, second.done)
        assertEquals(listOf("Trip", "Beach"), tagsOf(a))

        batch.metadata.beforeTakeBack = { runner.stop() }
        val stopped = undo()
        assertEquals(listOf("Trip"), tagsOf(a))
        assertTrue(stopped.wasStopped)
        assertEquals(0 to 1, stopped.done to stopped.rest)

        batch.metadata.beforeTakeBack = {}
        runner.undo()
        val undone = runBlocking { withTimeout(10_000) { runner.state.first { it is TagRun.Undone && it.rest == 0 } } }
        assertEquals(1, (undone as TagRun.Undone).done)
        assertArrayEquals(before, a.readBytes())
    }

    /** Two photos of one name in two folders are two photos, and nobody stopped anything. */
    @Test
    fun photosOfOneNameAreCountedEach() {
        val (a) = batch.metadataPhotos("a.jpg")
        val other = File(batch.folder.dir, "Other/a.jpg")
        a.copyTo(other)
        tag(a, other)
        listOf(a, other).forEach { it.appendText("edited") }
        val undone = undo()
        assertEquals(2, undone.failed.size)
        assertEquals(2, undone.rest)
        assertFalse(undone.wasStopped)
    }
}
