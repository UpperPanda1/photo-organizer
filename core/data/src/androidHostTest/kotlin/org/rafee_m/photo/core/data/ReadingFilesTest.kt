package org.rafee_m.photo.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Opening many photos: in order, a few at a time, and no further once the user has turned away. */
class ReadingFilesTest {
    @Test
    fun resultsKeepTheirOrderAndAtMostFourFilesAreOpenAtOnce() = runBlocking {
        val open = AtomicInteger()
        val most = AtomicInteger()
        val read = (1..FILES).toList().mapReadingFiles {
            most.accumulateAndGet(open.incrementAndGet(), ::maxOf)
            Thread.sleep(1)
            open.decrementAndGet()
            it * 2
        }
        assertEquals((1..FILES).map { it * 2 }, read)
        assertTrue(most.get() in 2..READERS, "${most.get()} at once")
    }

    @Test
    fun cancellingStopsBetweenTwoFiles() = runBlocking {
        val opened = AtomicInteger()
        val reading = async(Dispatchers.Default) {
            (1..FILES).toList().mapReadingFiles {
                opened.incrementAndGet()
                Thread.sleep(1)
            }
        }
        while (opened.get() < READERS) Thread.sleep(1)
        reading.cancel()
        val before = opened.get()
        assertFailsWith<CancellationException> { reading.await() }
        // Four being read and, at worst, four just begun.
        assertTrue(opened.get() <= before + 2 * READERS, "${opened.get() - before} more after stopping")
    }

    private companion object {
        const val FILES = 1_000
        const val READERS = 4
    }
}
