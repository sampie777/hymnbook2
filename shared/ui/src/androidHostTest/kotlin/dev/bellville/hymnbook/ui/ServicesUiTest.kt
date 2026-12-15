package dev.bellville.hymnbook.ui

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import dev.bellville.hymnbook.core.di.HymnJson
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.ServiceQr
import dev.bellville.hymnbook.core.share.IncomingQrBus
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.di.coreModule
import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.Verse
import dev.bellville.hymnbook.core.network.HymnTransport
import dev.bellville.hymnbook.core.pitch.NoTonePlayer
import dev.bellville.hymnbook.core.pitch.TonePlayer
import dev.bellville.hymnbook.core.share.NoTextSharer
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.storage.BundleCache
import dev.bellville.hymnbook.core.storage.InMemoryBundleCache
import dev.bellville.hymnbook.core.storage.InMemoryKeyValueStore
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.storage.NoSeedBundles
import dev.bellville.hymnbook.core.storage.SeedBundles
import dev.bellville.hymnbook.ui.di.uiModule
import java.io.File
import java.io.FileOutputStream
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.koin.core.context.GlobalContext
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
 * Plans two services on the same day through the real UI: create the morning service, add two hymns
 * through the picker, then create the evening service, and check both appear in order.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ServicesUiTest {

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
                verses = listOf(Verse("Verse 1", "Halleluja, lof sy die Heer.", "AF", 0, "v-1")),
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
            // No Koin context was started if the test failed early.
        }
    }

    private fun startApp(keyValueStore: KeyValueStore = InMemoryKeyValueStore()) {
        startKoin {
            allowOverride(true)
            modules(
                coreModule,
                uiModule,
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
            composeRule.onAllNodesWithText("Hymns").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun planTwoServicesOnTheSameDayAndAddHymns() {
        startApp()

        // Services tab, empty.
        composeRule.onAllNodesWithText("Services")[0].performClick()
        waitForText("No services planned")
        capture("10-services-empty")

        // Morning service: name, time, save.
        composeRule.onNodeWithText("New service").performClick()
        waitForText("Service name")
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Sunday morning service")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("09:00")
        capture("11-service-editor")
        composeRule.onNodeWithText("Save").performClick()
        waitForText("Add hymns")
        capture("12-service-detail-empty")

        // Add hymn #1 then #12 through the picker.
        composeRule.onNodeWithText("Add hymns").performClick()
        waitForText("Add hymns")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Hymn number").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("1")
        waitForText("Lofsy die Heer", substring = true)
        composeRule.onAllNodesWithText("Lofsy die Heer", substring = true)[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("1 hymn", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("13-service-picker")

        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNode(hasSetTextAction()).performTextInput("12")
        waitForText("Psalm 12", substring = true)
        composeRule.onAllNodesWithText("Psalm 12", substring = true)[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("2 hymns", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("14-service-picker-two")
        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText("Psalm 12", substring = true)
        waitForText("Lofsy die Heer", substring = true)
        capture("15-service-detail-two-hymns")

        // Back to the Services tab, then a second service on the same day.
        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText("Sunday morning service")
        composeRule.onNodeWithContentDescription("New service").performClick()
        waitForText("Service name")
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Sunday evening service")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("18:30")
        composeRule.onNodeWithText("Save").performClick()
        waitForText("Add hymns")
        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText("Sunday morning service")
        waitForText("Sunday evening service")
        capture("16-services-two-on-one-day")

        val dir = File("build/screenshots")
        val files = dir.listFiles { f -> f.name.endsWith(".png") }?.map { it.name }.orEmpty()
        assertTrue(files.any { it.startsWith("16-services-two-on-one-day") }, "screenshots: $files")
    }

    @Test
    fun pastServicesMoveToThePastSection() {
        val store = InMemoryKeyValueStore()
        kotlinx.coroutines.runBlocking {
            store.put(
                "serviceEvents",
                """[{"id":"e-old","name":"Old year service","date":"2020-12-31","time":"22:00","songs":[]},
                    {"id":"e-new","name":"New year service","date":"2030-01-01","time":"09:00","songs":[]}]""",
            )
        }
        startKoin {
            allowOverride(true)
            modules(
                coreModule,
                uiModule,
                module {
                    single<Json> { HymnJson }
                    single<HymnTransport> { fakeTransport }
                    single<KeyValueStore> { store }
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
            composeRule.onAllNodesWithText("Hymns").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Services")[0].performClick()
        waitForText("Old year service")
        waitForText("New year service")
        waitForText("UPCOMING")
        waitForText("PAST")
        capture("17-services-upcoming-past")
    }

    @Test
    fun serviceQrScreenShowsTheCodeAndShareActions() {
        val store = InMemoryKeyValueStore()
        val event = ServiceEvent(
            id = "e-qr",
            name = "Sunday morning service",
            date = "2026-12-20",
            time = "09:00",
            songs = listOf(SongListEntry("bundle-test", "s-1"), SongListEntry("bundle-test", "s-12")),
        )
        kotlinx.coroutines.runBlocking {
            val text = ServiceQr.encode(event) { "TB" }
            store.put("serviceEvents", """[{"id":"e-qr","name":"Sunday morning service","date":"2026-12-20","time":"09:00","songs":[{"bundleUuid":"bundle-test","songUuid":"s-1"},{"bundleUuid":"bundle-test","songUuid":"s-12"}]}]""")
            // Keep the encoded text for a sanity check that the screen's payload decodes.
            assertTrue(text.startsWith("HBK1:"))
        }
        startApp(store)
        composeRule.onAllNodesWithText("Services")[0].performClick()
        waitForText("Sunday morning service")
        composeRule.onAllNodesWithText("Sunday morning service")[0].performClick()
        waitForText("Add more hymns")
        composeRule.onNodeWithText("Show as QR code").performClick()
        waitForText("Share image")
        waitForText("Save image")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("QR code for", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        capture("18-service-qr")

        val dir = File("build/screenshots")
        val files = dir.listFiles { f -> f.name.endsWith(".png") }?.map { it.name }.orEmpty()
        assertTrue(files.any { it.startsWith("18-service-qr") }, "screenshots: $files")
    }

    @Test
    fun aQrCodeOfferedToTheAppImportsTheServiceAndOpensIt() {
        startApp()
        val event = ServiceEvent(
            id = "source",
            name = "Sunday evening service",
            date = "2026-12-27",
            time = "18:30",
            note = "Carols",
            songs = listOf(SongListEntry("bundle-test", "s-1"), SongListEntry("bundle-test", "s-12")),
        )
        val encoded = ServiceQr.encode(event) { "TB" }
        GlobalContext.get().get<IncomingQrBus>().offer(text = encoded)
        waitForText("Service imported")
        capture("19-import-dialog")
        composeRule.onNodeWithText("Open").performClick()
        waitForText("Sunday evening service")
        waitForText("Lofsy die Heer", substring = true)
        waitForText("Psalm 12", substring = true)
        capture("20-imported-service")

        // Offering the same code again must not duplicate the service.
        GlobalContext.get().get<IncomingQrBus>().offer(text = encoded)
        waitForText("Service already on this device")
        composeRule.onNodeWithText("Close").performClick()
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
