package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.LibraryDatabaseRepository
import com.example.data.db.LuminaDatabase
import com.example.data.scanner.LyricsParser
import com.example.data.storage.StorageManager
import com.example.model.FileSortOrder
import com.example.model.Song
import com.example.theme.ThemeConfig
import com.example.theme.ThemePreset
import com.example.ui.theme.buildLuminaTokens
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LuminaCoreTest {

    private lateinit var context: Context
    private lateinit var db: LuminaDatabase
    private lateinit var repo: LibraryDatabaseRepository
    private lateinit var tempDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LuminaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LibraryDatabaseRepository(db)
        tempDir = File(context.cacheDir, "test_storage_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `lrc parser parses synced multi timestamp lyrics with offset`() {
        val raw = """
            [ar:Test Artist]
            [offset:+500]
            [00:10.00][01:05.50]Chorus line
            [00:15.25]Second line
        """.trimIndent()

        val parsed = LyricsParser.parseLrc(raw, "Test.lrc")
        assertNotNull(parsed)
        assertTrue(parsed!!.isSynced)
        assertEquals(3, parsed.lines.size)
        assertEquals(10500L, parsed.lines[0].timestampMs)
        assertEquals("Chorus line", parsed.lines[0].text)
        assertEquals(15750L, parsed.lines[1].timestampMs)
        assertEquals(66000L, parsed.lines[2].timestampMs)
    }

    @Test
    fun `lrc parser handles plain text and rejects blank`() {
        assertNull(LyricsParser.parseLrc("   ", "Empty"))
        val plain = LyricsParser.parseLrc("Line one\nLine two", "Embedded")
        assertNotNull(plain)
        assertFalse(plain!!.isSynced)
        assertEquals(2, plain.lines.size)
    }

    @Test
    fun `all 8 liquid glass theme presets build valid tokens and support overrides`() {
        assertEquals(8, ThemePreset.entries.size)
        ThemePreset.entries.forEach { preset ->
            val cfg = ThemeConfig(preset = preset, isDarkMode = preset.isDarkDefault)
            val tokens = buildLuminaTokens(cfg)
            assertEquals(preset.isDarkDefault, tokens.isDark)
        }

        val whiteGlassTokens = buildLuminaTokens(
            ThemeConfig(preset = ThemePreset.WHITE_LIQUID_GLASS, isDarkMode = false)
        )
        assertFalse(whiteGlassTokens.isDark)

        val custom = ThemeConfig(
            preset = ThemePreset.CYBERPUNK,
            isDarkMode = true,
            useCustomAccent = true,
            customAccentArgb = 0xFF00F0FF,
            cornerRadiusDp = 18f
        )
        val customTokens = buildLuminaTokens(custom)
        assertEquals(0xFF00F0FF.toInt(), customTokens.accent.value.toInt().let {
            android.graphics.Color.argb(
                (customTokens.accent.alpha * 255).toInt(),
                (customTokens.accent.red * 255).toInt(),
                (customTokens.accent.green * 255).toInt(),
                (customTokens.accent.blue * 255).toInt()
            )
        })
        assertEquals(18f, customTokens.cardRadiusDp)
    }

    @Test
    fun `theme preferences repository persists theme and navigation customization`() = runTest {
        val prefsRepo = com.example.theme.ThemePreferencesRepository(context)
        val customNav = com.example.theme.NavigationConfig(
            position = com.example.theme.NavBarPosition.TOP,
            style = com.example.theme.NavBarStyle.ATTACHED,
            transparency = 0.62f,
            blurIntensity = 0.90f,
            cornerRadiusDp = 18f,
            heightDp = 72f,
            indicatorScale = 1.12f,
            animationSpeed = 1.4f,
            reflectionIntensity = 0.85f,
            iconSizeDp = 26f,
            backgroundStyle = com.example.theme.NavBarBackgroundStyle.PURE_WHITE_GLASS,
            activeIconStyle = com.example.theme.NavActiveIconStyle.NEON_RING,
            isVisible = true
        )
        prefsRepo.updateNavigationConfig(customNav)
        val loadedNav = prefsRepo.navigationConfigFlow.first()
        assertEquals(com.example.theme.NavBarPosition.TOP, loadedNav.position)
        assertEquals(com.example.theme.NavBarStyle.ATTACHED, loadedNav.style)
        assertEquals(com.example.theme.NavBarBackgroundStyle.PURE_WHITE_GLASS, loadedNav.backgroundStyle)
        assertEquals(com.example.theme.NavActiveIconStyle.NEON_RING, loadedNav.activeIconStyle)
        assertEquals(72f, loadedNav.heightDp)

        prefsRepo.selectThemePreset(ThemePreset.OCEAN_GLASS)
        val loadedTheme = prefsRepo.themeConfigFlow.first()
        assertEquals(ThemePreset.OCEAN_GLASS, loadedTheme.preset)
        assertTrue(loadedTheme.isDarkMode)
    }

    @Test
    fun `storage manager file operations create rename copy move delete work cleanly`() = runTest {
        val sm = StorageManager(context)
        val folderA = sm.createFolder(tempDir.absolutePath, "MusicA").getOrThrow()
        val folderB = sm.createFolder(tempDir.absolutePath, "MusicB").getOrThrow()
        val track = File(folderA, "neon_night.mp3").apply { writeText("audio-bytes") }

        val listA = sm.listDirectory(folderA.absolutePath, FileSortOrder.NAME, ascending = true, audioOnly = true).getOrThrow()
        assertEquals(1, listA.size)
        assertTrue(listA.first().isAudio)

        val renamed = sm.renameFile(track.absolutePath, "cyber_dawn.mp3").getOrThrow()
        assertEquals("cyber_dawn.mp3", renamed.name)

        val copiedCount = sm.copyFiles(listOf(renamed.absolutePath), folderB.absolutePath).getOrThrow()
        assertEquals(1, copiedCount)
        assertTrue(File(folderB, "cyber_dawn.mp3").exists())

        val deletedCount = sm.deleteFiles(listOf(renamed.absolutePath)).getOrThrow()
        assertEquals(1, deletedCount)
        assertFalse(renamed.exists())
    }

    @Test
    fun `room repository handles playlists reordering favorites and stats`() = runTest {
        val s1 = Song(1L, "Track One", "Artist", "Album", 10L, "Synth", 180_000L, 1, 2025, 1024L, 100L, 100L, "audio/mpeg", "/a/1.mp3", "content://1", null, "/a", "a")
        val s2 = Song(2L, "Track Two", "Artist", "Album", 10L, "Synth", 200_000L, 2, 2025, 2048L, 101L, 101L, "audio/mpeg", "/a/2.mp3", "content://2", null, "/a", "a")

        val plId = repo.createPlaylist("Night Drive")
        repo.addSongToPlaylist(plId, s1)
        repo.addSongToPlaylist(plId, s2)
        val initial = repo.observePlaylistSongRefs(plId).first()
        assertEquals(listOf(1L, 2L), initial.map { it.songId })

        repo.reorderPlaylistSongs(plId, listOf(s2, s1))
        val reordered = repo.observePlaylistSongRefs(plId).first()
        assertEquals(listOf(2L, 1L), reordered.map { it.songId })

        assertTrue(repo.toggleFavorite(s1))
        assertTrue(1L in repo.favoriteIdsFlow.first())
        assertFalse(repo.toggleFavorite(s1))
        assertFalse(1L in repo.favoriteIdsFlow.first())

        repo.recordTrackPlay(s2)
        repo.recordTrackPlay(s2)
        val stats = repo.mostPlayedStatsFlow.first()
        assertEquals(2, stats.first().playCount)
    }

    @Test
    fun `audio scanner deduplicates path aliases media ids and identical tracks`() {
        val msWithArt = Song(
            id = 42L,
            title = "Midnight City",
            artist = "Neon Pulse",
            album = "Afterglow",
            albumId = 7L,
            genre = "Synthwave",
            durationMs = 210_000L,
            trackNumber = 1,
            year = 2025,
            sizeBytes = 5_400_000L,
            dateAddedSec = 100L,
            dateModifiedSec = 200L,
            mimeType = "audio/mpeg",
            path = "/storage/emulated/0/Music/midnight.mp3",
            contentUri = "content://media/external/audio/media/42",
            artworkUri = "file:///cache/art.jpg",
            folderPath = "/storage/emulated/0/Music",
            folderName = "Music"
        )
        val syntheticDuplicate = msWithArt.copy(
            id = -99L,
            artworkUri = null,
            contentUri = "file:///storage/emulated/0/Music/midnight.mp3"
        )
        val copySameContent = msWithArt.copy(
            id = 88L,
            path = "/storage/emulated/0/Download/midnight_copy.mp3",
            artworkUri = null
        )
        val distinctSong = msWithArt.copy(
            id = 43L,
            title = "Starlight",
            path = "/storage/emulated/0/Music/starlight.mp3",
            sizeBytes = 6_100_000L
        )

        val deduped = com.example.data.scanner.AudioScanner.deduplicateSongs(
            listOf(syntheticDuplicate, copySameContent, msWithArt, distinctSong)
        )
        assertEquals(2, deduped.size)
        assertTrue(deduped.any { it.id == 42L && it.artworkUri == "file:///cache/art.jpg" })
        assertTrue(deduped.any { it.id == 43L })
    }

    @Test
    fun `indexed track dao syncSnapshot adds updates and prunes deleted tracks`() = runTest {
        val dao = db.indexedTrackDao()
        val t1 = com.example.data.db.IndexedTrackEntity(
            id = 1L, canonicalPath = "/music/a.mp3", title = "Alpha", artist = "A", album = "Alb",
            albumId = 1L, genre = "Pop", durationMs = 180000L, trackNumber = 1, year = 2025,
            sizeBytes = 1000L, dateAddedSec = 10L, dateModifiedSec = 20L, mimeType = "audio/mpeg",
            path = "/music/a.mp3", contentUri = "content://1", artworkUri = "file:///art1.jpg",
            folderPath = "/music", folderName = "music", bitrateKbps = 320, sampleRateHz = 44100
        )
        val t2 = t1.copy(id = 2L, canonicalPath = "/music/b.mp3", title = "Beta", path = "/music/b.mp3", contentUri = "content://2")
        dao.syncSnapshot(listOf(t1, t2))
        assertEquals(2, dao.getAllOnce().size)

        // Simulate t1 deleted, t2 kept
        dao.syncSnapshot(listOf(t2))
        val remaining = dao.getAllOnce()
        assertEquals(1, remaining.size)
        assertEquals(2L, remaining.first().id)
    }

    @Test
    fun `media item mapper preserves rich lock screen metadata`() {
        val song = Song(
            id = 101L,
            title = "Neon Horizon",
            artist = "Aoi Synth",
            album = "Starfall",
            albumId = 12L,
            genre = "Future Bass",
            durationMs = 225_000L,
            trackNumber = 4,
            year = 2026,
            sizeBytes = 6_000_000L,
            dateAddedSec = 500L,
            dateModifiedSec = 600L,
            mimeType = "audio/flac",
            path = "/music/neon.flac",
            contentUri = "content://media/external/audio/media/101",
            artworkUri = "file:///cache/neon.jpg",
            folderPath = "/music",
            folderName = "music"
        )
        val item = com.example.audio.MediaItemMapper.toMediaItem(song)
        assertEquals("101", item.mediaId)
        assertEquals("Neon Horizon", item.mediaMetadata.title.toString())
        assertEquals("Aoi Synth", item.mediaMetadata.artist.toString())
        assertEquals("Starfall", item.mediaMetadata.albumTitle.toString())
        assertEquals("Future Bass", item.mediaMetadata.genre.toString())
        assertEquals(4, item.mediaMetadata.trackNumber)
        assertEquals(2026, item.mediaMetadata.releaseYear)
        assertEquals("file:///cache/neon.jpg", item.mediaMetadata.artworkUri.toString())
    }

    @Test
    fun `playback service creates public lockscreen notification channel and binds session`() {
        val controller = org.robolectric.Robolectric.buildService(com.example.audio.PlaybackService::class.java)
            .create()
        val service = controller.get()
        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        val channel = nm.getNotificationChannel(com.example.audio.PlaybackService.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(android.app.NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)

        val binder = service.onBind(android.content.Intent("androidx.media3.session.MediaSessionService"))
        assertNotNull(binder)
        controller.destroy()
    }

    @Test
    fun `storage manager rejects self move descendant copy and dot traversal names`() = runTest {
        val sm = StorageManager(context)
        val parent = sm.createFolder(tempDir.absolutePath, "MusicRoot").getOrThrow()
        val child = sm.createFolder(parent.absolutePath, "AlbumSub").getOrThrow()
        val songFile = File(child, "track.mp3").apply { writeText("audio") }

        val moveIntoSelf = sm.moveFiles(listOf(parent.absolutePath), child.absolutePath)
        assertTrue(moveIntoSelf.isFailure)
        assertTrue(songFile.exists())

        val copyIntoSelf = sm.copyFiles(listOf(parent.absolutePath), child.absolutePath)
        assertTrue(copyIntoSelf.isFailure)

        assertTrue(sm.createFolder(parent.absolutePath, "..").isFailure)
        assertTrue(sm.renameFile(songFile.absolutePath, ".").isFailure)
        assertTrue(songFile.exists())
    }

    @Test
    fun `flac vorbis comment lyrics extraction handles large preceding metadata blocks`() = runTest {
        // Build a synthetic FLAC file with a 5000-byte PADDING block (type 1) before a VORBIS_COMMENT block (type 4)
        val flacFile = File(tempDir, "tagged_track.flac")
        val baos = java.io.ByteArrayOutputStream()
        baos.write("fLaC".toByteArray(Charsets.ISO_8859_1))

        // Block 1: PADDING (non-last, type 1, length = 5000)
        val padLen = 5000
        baos.write(0x01)
        baos.write((padLen ushr 16) and 0xFF)
        baos.write((padLen ushr 8) and 0xFF)
        baos.write(padLen and 0xFF)
        baos.write(ByteArray(padLen) { 0x2A })

        // Block 2: VORBIS_COMMENT (last = 0x84, type 4)
        val vendor = "lumina".toByteArray(Charsets.UTF_8)
        val comment = "LYRICS=[00:02.00]Hello from FLAC".toByteArray(Charsets.UTF_8)
        val vorbis = java.io.ByteArrayOutputStream()
        fun writeLeInt(v: Int) {
            vorbis.write(v and 0xFF)
            vorbis.write((v ushr 8) and 0xFF)
            vorbis.write((v ushr 16) and 0xFF)
            vorbis.write((v ushr 24) and 0xFF)
        }
        writeLeInt(vendor.size)
        vorbis.write(vendor)
        writeLeInt(1)
        writeLeInt(comment.size)
        vorbis.write(comment)
        val vBytes = vorbis.toByteArray()

        baos.write(0x84)
        baos.write((vBytes.size ushr 16) and 0xFF)
        baos.write((vBytes.size ushr 8) and 0xFF)
        baos.write(vBytes.size and 0xFF)
        baos.write(vBytes)

        flacFile.writeBytes(baos.toByteArray())

        val parsed = LyricsParser.loadLyricsForSong(context, flacFile.absolutePath, null)
        assertNotNull(parsed)
        assertTrue(parsed!!.isSynced)
        assertEquals(2000L, parsed.lines.first().timestampMs)
        assertEquals("Hello from FLAC", parsed.lines.first().text)
    }

    @Test
    fun `findOrCreatePlaylistByName and addSongToPlaylist prevent duplicate restore entries`() = runTest {
        val song = Song(5L, "Echo", "Artist", "Album", 1L, "Pop", 120_000L, 1, 2025, 1000L, 10L, 10L, "audio/mpeg", "/m/echo.mp3", "content://5", null, "/m", "m")
        val id1 = repo.findOrCreatePlaylistByName("Anime Openings")
        val id2 = repo.findOrCreatePlaylistByName("anime openings")
        assertEquals(id1, id2)

        repo.addSongToPlaylist(id1, song)
        repo.addSongToPlaylist(id2, song)
        val refs = repo.getPlaylistSongsOnce(id1)
        assertEquals(1, refs.size)
    }
}
