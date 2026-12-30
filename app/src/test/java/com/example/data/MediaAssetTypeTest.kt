package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaAssetTypeTest {

    @Test
    fun classifiesCommonMediaMimeTypes() {
        assertEquals(MediaAssetType.IMAGE, MediaAssetType.fromMimeType("image/jpeg"))
        assertEquals(MediaAssetType.IMAGE, MediaAssetType.fromMimeType("image/png"))
        assertEquals(MediaAssetType.VIDEO, MediaAssetType.fromMimeType("video/mp4"))
        assertEquals(MediaAssetType.AUDIO, MediaAssetType.fromMimeType("audio/mpeg"))
        assertEquals(MediaAssetType.AUDIO, MediaAssetType.fromMimeType("audio/wav"))
    }

    @Test
    fun classifiesMimeTypesCaseInsensitively() {
        assertEquals(MediaAssetType.IMAGE, MediaAssetType.fromMimeType("IMAGE/WEBP"))
        assertEquals(MediaAssetType.VIDEO, MediaAssetType.fromMimeType("Video/QuickTime"))
    }

    @Test
    fun unknownAndMissingMimeTypesRemainOtherFiles() {
        assertEquals(MediaAssetType.OTHER, MediaAssetType.fromMimeType("application/pdf"))
        assertEquals(MediaAssetType.OTHER, MediaAssetType.fromMimeType(null))
        assertEquals(MediaAssetType.OTHER, MediaAssetType.fromMimeType(""))
    }

    @Test
    fun unknownStoredTypeIdFallsBackSafely() {
        assertEquals(MediaAssetType.OTHER, MediaAssetType.fromId("future_media_kind"))
    }
}
