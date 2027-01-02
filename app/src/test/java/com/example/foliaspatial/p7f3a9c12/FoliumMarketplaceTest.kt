package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.FoliumCompatibilityLevel
import com.example.foliaspatial.p7f3a9c12.mods.FoliumMarketplaceClient
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoliumMarketplaceTest {

    @Test
    fun parseCatalogJson_classifiesCompatibleExperimentalAndIncompatibleMods() {
        val sampleCatalog = """
            {
              "mods": [
                {
                  "id": "visualizer52hz",
                  "name": "52Hz",
                  "version": "1.0.1",
                  "author": "Folia Mod Samples",
                  "description": "PixiJS lyric rings",
                  "origin": "official",
                  "channel": "release",
                  "category": "visualizer",
                  "hasMain": false,
                  "hasClient": true,
                  "permissions": [],
                  "depends": [],
                  "download": {
                    "url": "/downloads/visualizer52hz-1.0.1.zip",
                    "size": 377365,
                    "sha256": "abc123"
                  },
                  "preview": {
                    "url": "/previews/visualizer52hz-1.0.1.jpg"
                  }
                },
                {
                  "id": "desktop-node-mod",
                  "name": "Desktop Only",
                  "version": "2.0.0",
                  "origin": "community",
                  "channel": "release",
                  "category": "system",
                  "hasMain": true,
                  "hasClient": true,
                  "permissions": []
                },
                {
                  "id": "net-fetch-mod",
                  "name": "Net Fetch Mod",
                  "version": "1.0.0",
                  "origin": "community",
                  "channel": "release",
                  "category": "visualizer",
                  "hasMain": false,
                  "hasClient": true,
                  "permissions": ["net.fetch"]
                },
                {
                  "id": "ui-ext-mod",
                  "name": "UI Extension",
                  "version": "0.9.0",
                  "origin": "beta",
                  "channel": "beta",
                  "category": "interface",
                  "hasMain": false,
                  "hasClient": true,
                  "permissions": ["stageLayers"]
                }
              ]
            }
        """.trimIndent()

        val parsed = FoliumMarketplaceClient.parseCatalogJson(sampleCatalog).getOrThrow()
        assertEquals(4, parsed.size)

        val v52 = parsed.first { it.id == "visualizer52hz" }
        assertEquals(FoliumCompatibilityLevel.COMPATIBLE, v52.compatibility.level)
        assertEquals("https://folium-compound.cielaniska.top/downloads/visualizer52hz-1.0.1.zip", v52.downloadUrl)
        assertEquals("https://folium-compound.cielaniska.top/previews/visualizer52hz-1.0.1.jpg", v52.previewUrl)

        val uiExt = parsed.first { it.id == "ui-ext-mod" }
        assertEquals(FoliumCompatibilityLevel.EXPERIMENTAL, uiExt.compatibility.level)

        val desktop = parsed.first { it.id == "desktop-node-mod" }
        assertEquals(FoliumCompatibilityLevel.INCOMPATIBLE, desktop.compatibility.level)
        assertTrue(desktop.compatibility.reason.contains("Node"))

        val netFetch = parsed.first { it.id == "net-fetch-mod" }
        assertEquals(FoliumCompatibilityLevel.INCOMPATIBLE, netFetch.compatibility.level)
        assertTrue(netFetch.compatibility.reason.contains("net.fetch"))
    }

    @Test
    fun evaluateCompatibility_rejectsDependsAndMissingClient() {
        val depReport = FoliumMarketplaceClient.evaluateCompatibility(
            hasClient = true,
            hasMain = false,
            category = "visualizer",
            permissions = emptyList(),
            depends = listOf("shared-lib"),
        )
        assertEquals(FoliumCompatibilityLevel.INCOMPATIBLE, depReport.level)
        assertTrue(depReport.reason.contains("shared-lib"))

        val noClient = FoliumMarketplaceClient.evaluateCompatibility(
            hasClient = false,
            hasMain = false,
            category = "visualizer",
            permissions = emptyList(),
            depends = emptyList(),
        )
        assertEquals(FoliumCompatibilityLevel.INCOMPATIBLE, noClient.level)
    }

    @Test
    fun verifyFileSha256_matchesAndDetectsTampering() {
        val tmp = Files.createTempFile("folium_sha_", ".bin").toFile()
        try {
            tmp.writeText("folium-test-payload", Charsets.UTF_8)
            val actual = FoliumMarketplaceClient.computeFileSha256Hex(tmp)
            assertTrue(FoliumMarketplaceClient.verifyFileSha256(tmp, actual))
            assertTrue(FoliumMarketplaceClient.verifyFileSha256(tmp, "sha256:$actual"))
            assertFalse(FoliumMarketplaceClient.verifyFileSha256(tmp, "0000000000000000"))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun installFromZipFile_explicitlyRejectsUnsupportedPermissionMod() {
        val storage = Files.createTempDirectory("folium_store_").toFile()
        val zipFile = File(storage, "bad_perm.zip")
        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                zos.putNextEntry(ZipEntry("mod.json"))
                zos.write(
                    """
                    {
                      "folium": 1,
                      "id": "bad-perm-mod",
                      "name": "Bad Perm",
                      "version": "1.0.0",
                      "client": "client.mjs",
                      "permissions": ["net.fetch"]
                    }
                    """.trimIndent().toByteArray(Charsets.UTF_8),
                )
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("client.mjs"))
                zos.write("export default function activate() {}".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val store = FoliumVisualModStore(storage)
            val res = store.installFromZipFile(zipFile)
            assertTrue(res.isFailure)
            val msg = res.exceptionOrNull()?.message.orEmpty()
            assertTrue("Expected explicit incompatibility message, got: $msg", msg.contains("不兼容") && msg.contains("net.fetch"))
        } finally {
            storage.deleteRecursively()
        }
    }

    @Test
    fun parseRegistrySnapshotJson_parsesTuningsAndPermissionIsCompatible() {
        val report = FoliumMarketplaceClient.evaluateCompatibility(
            hasClient = true,
            hasMain = false,
            category = "visualizer",
            permissions = listOf("visualizer.tuning"),
            depends = emptyList(),
        )
        assertEquals(FoliumCompatibilityLevel.COMPATIBLE, report.level)

        val snapJson = """
            {
              "visualizers": [],
              "backgrounds": [],
              "stageLayers": [],
              "tunings": [
                {
                  "fullId": "k3panel:sonnet-deep-tuning",
                  "modId": "k3panel",
                  "localId": "sonnet-deep-tuning",
                  "target": "sonnet",
                  "label": "K3Panel 商籁深度精调",
                  "settings": [
                    { "key": "cameraScale", "type": "number", "label": "相机倍率", "min": 0.2, "max": 2.0, "step": 0.05, "defaultValue": 1.0 }
                  ]
                }
              ],
              "modErrors": {}
            }
        """.trimIndent()

        val snap = FoliumVisualModStore.parseRegistrySnapshotJson(snapJson)
        assertEquals(1, snap.tunings.size)
        val t = snap.tunings.first()
        assertEquals("k3panel:sonnet-deep-tuning", t.fullId)
        assertEquals("sonnet", t.target)
        assertEquals(1, t.settings.size)
        assertEquals("cameraScale", t.settings.first().key)
    }

    @Test
    fun isSpatialSplitEffective_handlesTransparentAndOpaqueCommunityMods() {
        val cfg = com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig(
            spatialLayeredStage = true,
            visualizerMode = com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode.MONET,
        )
        assertTrue(cfg.isSpatialSplitEffective())
        assertFalse(
            cfg.copy(visualizerMode = com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode.LUMIERE)
                .isSpatialSplitEffective(),
        )
        assertTrue(cfg.isSpatialSplitEffective(hasActiveModViz = true, activeModVizAllowsHostBg = true, hasActiveModBg = false))
        assertFalse(cfg.isSpatialSplitEffective(hasActiveModViz = true, activeModVizAllowsHostBg = false, hasActiveModBg = false))
        assertFalse(cfg.isSpatialSplitEffective(hasActiveModViz = true, activeModVizAllowsHostBg = true, hasActiveModBg = true))
        assertFalse(cfg.isSpatialSplitEffective(hasActiveModViz = false, activeModVizAllowsHostBg = true, hasActiveModBg = true))
    }

    @Test
    fun parseCatalogJson_parsesOptionalFoliaSpaceAndRanksPicoOptimizedFirst() {
        val catalog = """
            {
              "mods": [
                {
                  "id": "alpha-desktop-viz",
                  "name": "Alpha Viz",
                  "version": "1.0.0",
                  "origin": "official",
                  "category": "visualizer",
                  "hasMain": false,
                  "hasClient": true
                },
                {
                  "id": "zeta-pico-viz",
                  "name": "Zeta Spatial",
                  "version": "1.0.0",
                  "origin": "community",
                  "category": "visualizer",
                  "hasMain": false,
                  "hasClient": true,
                  "foliaSpace": {
                    "specVersion": 1,
                    "picoOptimized": true,
                    "spatialMode": "transparent-layer",
                    "companionSupported": true,
                    "maxDpr": 1.35
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = FoliumMarketplaceClient.parseCatalogJson(catalog).getOrThrow()
        assertEquals(2, parsed.size)
        // PICO-optimized compatible community mod surfaces ahead of regular compatible mods
        assertEquals("zeta-pico-viz", parsed[0].id)
        assertTrue(parsed[0].foliaSpace?.picoOptimized == true)
        assertEquals(
            com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialMode.TRANSPARENT_LAYER,
            parsed[0].foliaSpace?.spatialMode,
        )
        assertEquals(null, parsed[1].foliaSpace)
    }
}
