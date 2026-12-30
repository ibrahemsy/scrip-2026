package com.example.creative

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreativeAssetCatalogTest {
    @Test fun parsesIndividualAssetPath(){
        val json="""{"schemaVersion":1,"assets":[{"id":"triangle","titleAr":"مثلث","type":"shape","categoryAr":"هندسة","descriptionAr":"شكل متجهي","path":"assets/creative-library/shapes/triangle.json","blobSha1":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa","sizeBytes":120}]}"""
        val result=parseCreativeAssetCatalog(json)
        assertEquals(1,result.size);assertEquals(CreativeAssetType.SHAPE,result.first().type)
        assertEquals("assets/creative-library/shapes/triangle.json",result.first().dataPath)
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsTraversal(){
        val json="""{"schemaVersion":1,"assets":[{"id":"triangle","titleAr":"مثلث","type":"shape","categoryAr":"هندسة","descriptionAr":"","path":"assets/creative-library/shapes/../secret.json","blobSha1":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa","sizeBytes":120}]}"""
        parseCreativeAssetCatalog(json)
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsDuplicateIds(){
        val item="""{"id":"triangle","titleAr":"مثلث","type":"shape","categoryAr":"هندسة","descriptionAr":"","path":"assets/creative-library/shapes/triangle.json","blobSha1":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa","sizeBytes":120}"""
        parseCreativeAssetCatalog("""{"schemaVersion":1,"assets":[$item,$item]}""")
    }
    @Test fun unknownAnimationUsesSafeFallback(){
        assertTrue(com.example.model.ElementAnimation.fromId("unsafe-animation")==com.example.model.ElementAnimation.DRAW_HAND)
    }
}
