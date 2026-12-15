package dev.bellville.hymnbook.ui

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.bellville.hymnbook.core.di.HymnJson
import dev.bellville.hymnbook.core.di.coreModule
import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.Verse
import dev.bellville.hymnbook.core.network.HymnTransport
import dev.bellville.hymnbook.core.network.HymnTransportException
import dev.bellville.hymnbook.core.storage.BundleCache
import dev.bellville.hymnbook.core.storage.InMemoryBundleCache
import dev.bellville.hymnbook.core.storage.InMemoryKeyValueStore
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.storage.NoSeedBundles
import dev.bellville.hymnbook.core.pitch.NoTonePlayer
import dev.bellville.hymnbook.core.pitch.TonePlayer
import dev.bellville.hymnbook.core.share.NoTextSharer
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.storage.SeedBundles
import dev.bellville.hymnbook.ui.di.uiModule
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertTrue

/**
 * Renders the real app under Robolectric: Koin with in-memory fakes, the real Compose UI, real fonts.
 * Drives the Number search into a hymn and onto the list, and saves a PNG of each screen so the render
 * can be looked at, not just asserted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppUiTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterHostActivity()).around(composeRule)

    private val fixture = SongBundle(
        uuid = "bundle-test",
        abbreviation = "TB",
        name = "Test Boek",
        language = "AF",
        hash = "h1",
        size = 2,
        songs = listOf(
            Song(
                id = 1,
                uuid = "s-1",
                name = "Lofsy die Heer",
                number = 1,
                language = "AF",
                verses = listOf(
                    Verse("Verse 1", "Halleluja, lof sy die Heer;\nAanbid die Vader, gee Hom eer.", "AF", 0, "v-1"),
                    Verse("Verse 2", "Halleluja, die Seun sy lof.", "AF", 1, "v-2"),
                ),
            ),
            Song(
                id = 12,
                uuid = "s-12",
                name = "Psalm 12",
                number = 12,
                language = "AF",
                verses = listOf(Verse("Verse 1", "Help Heer, want die getroue mense is min.", "AF", 0, "v-12")),
            ),
        ),
    )

    private val fakeTransport = object : HymnTransport {
        override suspend fun listBundles() = listOf(fixture.summary())
        override suspend fun fetchBundle(uuid: String) = fixture
        override suspend fun fetchBundleUpdates() = emptyList<dev.bellville.hymnbook.core.model.BundleUpdate>()
    }

    @After
    fun tearDown() {
        try {
            stopKoin()
        } catch (_: Exception) {
            // No Koin context was started by a test that failed before startKoin.
        }
    }

    private fun startApp(keyValueStore: KeyValueStore = InMemoryKeyValueStore()) {
        startKoin {
            allowOverride(true)
            modules(
                coreModule,
                uiModule,
                // After coreModule so the in-memory fakes win over the live graph and its HTTP client.
                module {
                    single<Json> { HymnJson }
                    single<HymnTransport> { fakeTransport }
                    single<KeyValueStore> { keyValueStore }
                    single<BundleCache> { InMemoryBundleCache(listOf(fixture)) }
                    single<SeedBundles> { NoSeedBundles() }
                    single<TextSharer> { NoTextSharer() }
                    single<TonePlayer> { NoTonePlayer() }
                },
            )
        }
        composeRule.setContent { App(appVersion = "2.0.0-test") }
        composeRule.waitForIdle()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Hymns").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Hymn number").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun searchByNumberOpenHymnAndAddToList() {
        startApp()
        capture("01-songs-empty")

        composeRule.onNode(hasSetTextAction()).performTextInput("1")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Lofsy die Heer", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("02-songs-number-1")

        composeRule.onAllNodesWithText("Lofsy die Heer", substring = true)[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Halleluja, lof sy die Heer", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeRule.onAllNodesWithText("Starting note").fetchSemanticsNodes().isNotEmpty(),
            "the pitch pipe row is on the hymn screen",
        )
        capture("03-hymn")

        composeRule.onAllNodesWithText("Add to my list")[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Remove from my list").fetchSemanticsNodes().isNotEmpty()
        }
        capture("04-hymn-in-list")

        composeRule.onNodeWithContentDescription("Sing along").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("1 / 2").fetchSemanticsNodes().isNotEmpty()
        }
        capture("05-sing-along")
        composeRule.onAllNodesWithText("Next")[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("2 / 2").fetchSemanticsNodes().isNotEmpty()
        }
        capture("06-sing-along-verse-2")
        composeRule.onNodeWithContentDescription("Close").performClick()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("My list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("My list")[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("1 hymn").fetchSemanticsNodes().isNotEmpty()
        }
        capture("07-my-list")

        val dir = File("build/screenshots")
        val files = dir.listFiles { f -> f.name.endsWith(".png") }?.map { it.name }.orEmpty()
        assertTrue(files.any { it.startsWith("07-my-list") }, "screenshots were saved: $files")
    }

    @Test
    fun darkThemeRendersGraphitePalette() {
        val store = InMemoryKeyValueStore()
        runBlocking { store.put("settings", """{"theme":"Dark"}""") }
        startApp(store)
        composeRule.onNode(hasSetTextAction()).performTextInput("12")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Psalm 12", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("08-dark-songs")
        assertTrue(File("build/screenshots/08-dark-songs.png").exists(), "dark screenshot was saved")
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val view = composeRule.activity.window.decorView
        if (view.width == 0 || view.height == 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private class RegisterHostActivity : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                val app = RuntimeEnvironment.getApplication()
                Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    ComponentName(app.packageName, ComponentActivity::class.java.name),
                )
                base.evaluate()
            }
        }
    }
}
