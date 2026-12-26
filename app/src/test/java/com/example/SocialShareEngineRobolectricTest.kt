package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.share.ShareOutcome
import com.example.share.SocialShareEngine
import java.io.File
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SocialShareEngineRobolectricTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val sampleOriginal = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.ORIGINAL_KAADHAL.id, 1),
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = "first_love",
        chapterName = "காதல் தொடக்கம்",
        line1 = "கண்களும் கதைகள் பேசும் காலம்",
        line2 = "நெஞ்சினில் நிறைந்த காதல் தாளம்",
        meaning = "பார்வைகளே அன்பின் மொழியாக மாறும் அழகிய தருணம்.",
        explanation = "காதல் தொடக்கத்தில் சொற்கள் இல்லாமலேயே உணர்வுகள் புரிகின்றன.",
        realLifeExample = "முதல் பார்வையில் ஏற்பட்ட அமைதி.",
        lifeLesson = "உண்மையான அன்பு இயல்பாகவே புரியும்."
    )

    private val sampleClassical = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.THIRUVALLUVAR.id, 1),
        collectionId = KuralCollection.THIRUVALLUVAR.id,
        kuralNumber = 1,
        sectionId = "aram",
        chapterName = "கடவுள் வாழ்த்து",
        line1 = "அகர முதல எழுத்தெல்லாம் ஆதி",
        line2 = "பகவன் முதற்றே உலகு",
        meaning = "எழுத்துக்களுக்கெல்லாம் அகரம் முதல்; உலகிற்கு ஆதி பகவன் முதல்.",
        explanation = "எல்லா எழுத்துக்களுக்கும் அ முதல் எழுத்து போல உலகத்திற்கு இறைவன் முதல்."
    )

    @Test
    fun officialUrls_matchSparklingMathWorkerAndCollections() {
        val expected = "https://sparkling-math-40e5.govindharaj716.workers.dev/"
        assertEquals(expected, KuralShareTemplate.OFFICIAL_WEBSITE_URL)
        assertEquals(expected, context.getString(R.string.official_website_url))
        assertEquals("sparkling-math-40e5.govindharaj716.workers.dev", context.getString(R.string.official_website_host))
        assertEquals("${expected}?col=original", KuralShareTemplate.buildCollectionUrl(KuralCollection.ORIGINAL_KAADHAL))
        assertEquals("${expected}?col=thiruvalluvar", KuralShareTemplate.buildCollectionUrl(KuralCollection.THIRUVALLUVAR))
        assertEquals("${expected}?col=original#verse/original/1", KuralShareTemplate.buildKuralUrl(sampleOriginal))
        assertEquals("${expected}?col=thiruvalluvar#verse/thiruvalluvar/1", KuralShareTemplate.buildKuralUrl(sampleClassical))
    }

    @Test
    fun socialUrlBuilders_preserveTamilUnicodeAndOfficialUrl() {
        val url = KuralShareTemplate.buildKuralUrl(sampleOriginal)
        val shareText = KuralShareTemplate.buildShareText(context, sampleOriginal, AppLanguage.TAMIL, null)

        val wa = SocialShareEngine.buildWhatsAppUrl(shareText)
        assertTrue(wa.startsWith("https://wa.me/?text="))
        val waDecoded = URLDecoder.decode(wa.substringAfter("?text="), StandardCharsets.UTF_8.name())
        assertTrue(waDecoded.contains("காதல் திருக்குறள்"))
        assertTrue(waDecoded.contains(sampleOriginal.line1))
        assertTrue(waDecoded.contains(KuralShareTemplate.CREATOR_TA))
        assertTrue(waDecoded.contains(KuralShareTemplate.OFFICIAL_WEBSITE_URL))

        val fb = SocialShareEngine.buildFacebookSharerUrl(url, shareText)
        assertTrue(fb.startsWith("https://www.facebook.com/sharer/sharer.php?u="))
        val fbU = URLDecoder.decode(fb.substringAfter("u=").substringBefore("&quote="), StandardCharsets.UTF_8.name())
        assertEquals(url, fbU)
        val fbQuote = URLDecoder.decode(fb.substringAfter("&quote="), StandardCharsets.UTF_8.name())
        assertTrue(fbQuote.contains(sampleOriginal.line1))

        val shortX = SocialShareEngine.buildShortXText(sampleClassical, "திருவள்ளுவர் திருக்குறள்")
        assertTrue(shortX.length <= 220)
        val xUrl = SocialShareEngine.buildXIntentUrl(shortX, KuralShareTemplate.buildKuralUrl(sampleClassical))
        assertTrue(xUrl.startsWith("https://twitter.com/intent/tweet?text="))
        val xText = URLDecoder.decode(xUrl.substringAfter("text=").substringBefore("&url="), StandardCharsets.UTF_8.name())
        assertTrue(xText.contains("அகர முதல"))
    }

    @Test
    fun httpUrlValidator_blocksDangerousSchemes() {
        assertTrue(SocialShareEngine.isHttpOrHttpsUrl("https://sparkling-math-40e5.govindharaj716.workers.dev/"))
        assertTrue(SocialShareEngine.isHttpOrHttpsUrl("http://example.com/"))
        assertFalse(SocialShareEngine.isHttpOrHttpsUrl("javascript:alert(1)"))
        assertFalse(SocialShareEngine.isHttpOrHttpsUrl("file:///etc/passwd"))
        assertFalse(SocialShareEngine.isHttpOrHttpsUrl("content://com.example/secret"))
        assertFalse(SocialShareEngine.isHttpOrHttpsUrl("data:text/html,<h1>x</h1>"))
        assertFalse(SocialShareEngine.isHttpOrHttpsUrl("intent://scan/#Intent;end"))
    }

    @Test
    fun shareIntentsAndFileProvider_configuredSecurely() {
        val dir = File(context.cacheDir, "shared_kurals").apply { mkdirs() }
        val file = File(dir, "test_share_1.png").apply { writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)) }
        val uri = SocialShareEngine.getFileProviderUri(context, file)
        assertEquals("content", uri.scheme)
        assertTrue(uri.authority!!.endsWith(".fileprovider"))

        val textIntent = SocialShareEngine.buildTextShareIntent("தமிழ்", "காதல் திருக்குறள்", SocialShareEngine.PKG_WHATSAPP)
        assertEquals(Intent.ACTION_SEND, textIntent.action)
        assertEquals("text/plain", textIntent.type)
        assertEquals(SocialShareEngine.PKG_WHATSAPP, textIntent.`package`)
        assertEquals("தமிழ்", textIntent.getStringExtra(Intent.EXTRA_TEXT))

        val imgIntent = SocialShareEngine.buildImageShareIntent(uri, "காதல் திருக்குறள்", SocialShareEngine.PKG_INSTAGRAM)
        assertEquals(Intent.ACTION_SEND, imgIntent.action)
        assertEquals("image/png", imgIntent.type)
        assertEquals(SocialShareEngine.PKG_INSTAGRAM, imgIntent.`package`)
        assertEquals(uri, imgIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertTrue((imgIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertNotNull(imgIntent.clipData)

        val storyIntent = SocialShareEngine.buildInstagramStoryIntent(uri, context.packageName)
        assertEquals(SocialShareEngine.ACTION_INSTAGRAM_STORY, storyIntent.action)
        assertEquals(SocialShareEngine.PKG_INSTAGRAM, storyIntent.`package`)
        assertEquals("image/png", storyIntent.type)
        assertEquals(uri, storyIntent.data)
        assertTrue((storyIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        file.delete()
    }

    @Test
    fun cleanupOldSharedImages_removesOnlyStaleFiles() {
        val dir = File(context.cacheDir, "shared_kurals").apply { mkdirs() }
        val oldFile = File(dir, "stale.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(System.currentTimeMillis() - 48L * 60L * 60L * 1000L)
        }
        val freshFile = File(dir, "fresh.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(System.currentTimeMillis())
        }
        val deleted = SocialShareEngine.cleanupOldSharedImages(context)
        assertTrue(deleted >= 1)
        assertFalse(oldFile.exists())
        assertTrue(freshFile.exists())
        freshFile.delete()
    }

    @Test
    fun copyText_andMeaningOnly_workWithTamilUnicode() {
        val meaning = SocialShareEngine.buildMeaningOnlyText(context, sampleOriginal, AppLanguage.TAMIL, null)
        assertTrue(meaning.contains(sampleOriginal.meaning))
        assertTrue(meaning.contains(KuralShareTemplate.CREATOR_TA))
        val outcome = SocialShareEngine.copyText(context, meaning, "Meaning")
        assertTrue(outcome is ShareOutcome.Copied)
    }

    @Test
    fun renderKuralScrollBitmap_generates1080x1350ForBothCollections() {
        val originalBmp = KuralImageSharer.renderKuralScrollBitmap(context, sampleOriginal)
        assertEquals(1080, originalBmp.width)
        assertEquals(1350, originalBmp.height)
        originalBmp.recycle()

        val classicalBmp = KuralImageSharer.renderKuralScrollBitmap(context, sampleClassical)
        assertEquals(1080, classicalBmp.width)
        assertEquals(1350, classicalBmp.height)
        classicalBmp.recycle()
    }
}
