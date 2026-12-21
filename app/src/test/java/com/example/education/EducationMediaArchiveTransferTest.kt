package com.example.education

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EducationMediaArchiveTransferTest {

    @Test
    fun copiesLargeStreamsWithoutChangingTheirBytes() {
        val expected = ByteArray(2 * 1024 * 1024 + 137) { index ->
            (index % 251).toByte()
        }
        val output = ByteArrayOutputStream()

        val copiedBytes = EducationMediaArchiveTransfer.copyStream(
            input = ByteArrayInputStream(expected),
            output = output,
        )

        assertEquals(expected.size.toLong(), copiedBytes)
        assertArrayEquals(expected, output.toByteArray())
    }

    @Test
    fun emptyStreamCopiesAsZeroBytes() {
        val output = ByteArrayOutputStream()

        val copiedBytes = EducationMediaArchiveTransfer.copyStream(
            input = ByteArrayInputStream(ByteArray(0)),
            output = output,
        )

        assertEquals(0L, copiedBytes)
        assertArrayEquals(ByteArray(0), output.toByteArray())
    }
}
