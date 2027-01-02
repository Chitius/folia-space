package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModSurfaceOverride
import com.example.foliaspatial.p7f3a9c12.model.FoliumPicoSpatialMeta
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingType
import com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialCapabilityResolver
import com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialMode
import com.example.foliaspatial.p7f3a9c12.mods.FoliumVisualModStore
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_REST_HOVER_Z_LIFT_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_WALL_Z_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRestHoverTileZDp
import com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoliumVisualModTest {

    private fun writeZip(target: File, entries: Map<String, String>) {
        ZipOutputStream(FileOutputStream(target)).use { zos ->
            for ((name, content) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }

    @Test
    fun installsValidRootAndWrappedZipMods() {
        val dir = Files.createTempDirectory("folium_mod_zip_ok").toFile()
        try {
            val store = FoliumVisualModStore(dir)

            // 1) Root-level mod.json
            val zip1 = File(dir, "root-mod.zip")
            writeZip(
                zip1,
                mapOf(
                    "mod.json" to """{"folium":1,"id":"test-root","name":"Test Root","version":"1.2.0","client":"client.mjs"}""",
                    "client.mjs" to "export default function activate() {}",
                ),
            )
            val m1 = store.installFromZipFile(zip1).getOrThrow()
            assertEquals("test-root", m1.id)
            assertEquals("1.2.0", m1.version)
            assertTrue(m1.enabled)

            // 2) Single wrapper folder mod.json
            val zip2 = File(dir, "wrapped-mod.zip")
            writeZip(
                zip2,
                mapOf(
                    "my-wrapped/mod.json" to """{"folium":2,"id":"test-wrapped","name":"Wrapped Mod","version":"0.9.0","client":"src/index.mjs"}""",
                    "my-wrapped/src/index.mjs" to "export default function activate() {}",
                ),
            )
            val m2 = store.installFromZipFile(zip2).getOrThrow()
            assertEquals("test-wrapped", m2.id)
            assertEquals("src/index.mjs", m2.clientEntry)
            assertEquals(2, store.listInstalledMods().size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsPathTraversalAndNodeOnlyMods() {
        val dir = Files.createTempDirectory("folium_mod_security").toFile()
        try {
            val store = FoliumVisualModStore(dir)

            val badZip = File(dir, "traversal.zip")
            writeZip(
                badZip,
                mapOf(
                    "../evil.mjs" to "bad",
                    "mod.json" to """{"id":"bad-mod","client":"client.mjs"}""",
                    "client.mjs" to "export default () => {}",
                ),
            )
            val traversalResult = store.installFromZipFile(badZip)
            assertTrue(traversalResult.isFailure)
            assertEquals(0, store.listInstalledMods().size)

            val nodeOnlyZip = File(dir, "node-only.zip")
            writeZip(
                nodeOnlyZip,
                mapOf(
                    "mod.json" to """{"folium":2,"id":"node-source","name":"Node Only","main":"index.cjs"}""",
                    "index.cjs" to "module.exports = {};",
                ),
            )
            val nodeOnlyResult = store.installFromZipFile(nodeOnlyZip)
            assertTrue(nodeOnlyResult.isFailure)
            assertTrue(nodeOnlyResult.exceptionOrNull()?.message.orEmpty().contains("Node"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun builtInSamplesLifecycleParamsAndUninstall() {
        val dir = Files.createTempDirectory("folium_mod_samples").toFile()
        try {
            val store1 = FoliumVisualModStore(dir)
            val samples = store1.installBuiltInSamples()
            assertEquals(3, samples.size)
            assertEquals(3, store1.listInstalledMods().size)

            store1.setModEnabled(FoliumVisualModStore.SAMPLE_AURORA_ID, false)
            store1.setParamValue("visualizer:${FoliumVisualModStore.SAMPLE_AURORA_ID}:aurora-text", "fontScale", "1.25")

            // Reload from disk in fresh instance
            val store2 = FoliumVisualModStore(dir)
            val aurora = store2.listInstalledMods().first { it.id == FoliumVisualModStore.SAMPLE_AURORA_ID }
            assertFalse(aurora.enabled)
            assertEquals(
                "1.25",
                store2.getAllParams()["visualizer:${FoliumVisualModStore.SAMPLE_AURORA_ID}:aurora-text"]?.get("fontScale"),
            )

            val bootstrap = store2.buildBootstrapJson(visualModsEnabled = true, activeModVizId = null, activeModBgId = null)
            assertFalse(bootstrap.contains(""""id":"sample-aurora-visualizer""""))
            assertTrue(bootstrap.contains(""""id":"sample-nebula-bg""""))

            store2.resetParams("visualizer:${FoliumVisualModStore.SAMPLE_AURORA_ID}:aurora-text")
            assertTrue(store2.getAllParams().isEmpty())

            assertTrue(store2.uninstallMod(FoliumVisualModStore.SAMPLE_AURORA_ID))
            assertEquals(2, store2.listInstalledMods().size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun parsesRegistrySnapshotJsonWithSettingsAndErrors() {
        val json = """
            {
              "visualizers": [
                {
                  "fullId": "mod:sample-aurora-visualizer:aurora-text",
                  "modId": "sample-aurora-visualizer",
                  "localId": "aurora-text",
                  "label": "虹光",
                  "order": 420,
                  "hostBackground": true,
                  "settings": [
                    { "key": "fontScale", "type": "number", "label": "字号缩放", "min": 0.7, "max": 1.4, "step": 0.05, "defaultValue": "1.0" },
                    { "key": "mirror", "type": "boolean", "label": "镜像", "defaultValue": "false" }
                  ]
                }
              ],
              "backgrounds": [
                { "fullId": "mod:sample-nebula-bg:nebula-ribbon", "modId": "sample-nebula-bg", "localId": "nebula-ribbon", "label": "星尘极光", "order": 410 }
              ],
              "stageLayers": [
                { "fullId": "mod:sample-cinematic-frame:cinematic-frame", "modId": "sample-cinematic-frame", "localId": "cinematic-frame", "slot": "player.stage.front", "order": 400 }
              ],
              "modErrors": {
                "broken-mod": "SyntaxError: unexpected token"
              }
            }
        """.trimIndent()

        val snap = FoliumVisualModStore.parseRegistrySnapshotJson(json)
        assertEquals(1, snap.visualizers.size)
        assertEquals(2, snap.visualizers[0].settings.size)
        assertEquals(FoliumSettingType.NUMBER, snap.visualizers[0].settings[0].type)
        assertEquals(FoliumSettingType.BOOLEAN, snap.visualizers[0].settings[1].type)
        assertEquals(1, snap.backgrounds.size)
        assertEquals(1, snap.stageLayers.size)
        assertEquals("player.stage.front", snap.stageLayers[0].slot)
        assertEquals("SyntaxError: unexpected token", snap.modErrors["broken-mod"])
    }

    @Test
    fun foliumModPerformanceMode_serializesIntoBootstrapAndCyclesCleanly() {
        assertEquals(FoliumModPerformanceMode.BALANCED, FoliumModPerformanceMode.fromId(null))
        assertEquals(FoliumModPerformanceMode.PERFORMANCE, FoliumModPerformanceMode.fromId("performance"))
        assertEquals(FoliumModPerformanceMode.NATIVE, FoliumModPerformanceMode.fromId("native"))
        assertFalse(FoliumModPerformanceMode.NATIVE.isOptimized)
        assertTrue(FoliumModPerformanceMode.BALANCED.isOptimized)
        assertEquals(FoliumModPerformanceMode.PERFORMANCE, FoliumModPerformanceMode.BALANCED.cycleQuick())
        assertEquals(FoliumModPerformanceMode.CRISP, FoliumModPerformanceMode.PERFORMANCE.cycleQuick())
        assertEquals(FoliumModPerformanceMode.NATIVE, FoliumModPerformanceMode.CRISP.cycleQuick())
        assertEquals(FoliumModPerformanceMode.BALANCED, FoliumModPerformanceMode.NATIVE.cycleQuick())

        val dir = Files.createTempDirectory("folium_mod_perf_bootstrap").toFile()
        try {
            val store = FoliumVisualModStore(dir)
            val json = JSONObject(
                store.buildBootstrapJson(
                    visualModsEnabled = true,
                    activeModVizId = "mod:demo:viz",
                    activeModBgId = null,
                    perfMode = FoliumModPerformanceMode.PERFORMANCE,
                ),
            )
            val perf = json.getJSONObject("perfProfile")
            assertEquals("performance", perf.getString("mode"))
            assertEquals(0.55, perf.getDouble("dprScale"), 1e-4)
            assertEquals("low", perf.getString("renderQuality"))
            assertEquals(30, perf.getInt("maxFps"))
            assertEquals(0.25, perf.getDouble("shadowBlurScale"), 1e-4)
            assertTrue(perf.getBoolean("disableWebGlAntialias"))
            assertTrue(perf.getBoolean("simplifyCssFilters"))

            val balJson = JSONObject(
                store.buildBootstrapJson(
                    visualModsEnabled = true,
                    activeModVizId = null,
                    activeModBgId = "mod:particles3d:stage",
                    perfMode = FoliumModPerformanceMode.BALANCED,
                ),
            )
            val balPerf = balJson.getJSONObject("perfProfile")
            assertEquals("balanced", balPerf.getString("mode"))
            assertEquals(0.90, balPerf.getDouble("dprScale"), 1e-4)
            assertEquals(45, balPerf.getInt("maxFps"))
            assertTrue(balPerf.getBoolean("disableWebGlAntialias"))

            val crispPerf = JSONObject(
                store.buildBootstrapJson(
                    visualModsEnabled = true,
                    activeModVizId = "mod:demo:viz",
                    activeModBgId = null,
                    perfMode = FoliumModPerformanceMode.CRISP,
                ),
            ).getJSONObject("perfProfile")
            assertEquals(1.35, crispPerf.getDouble("dprScale"), 1e-4)
            assertEquals(60, crispPerf.getInt("maxFps"))
            assertFalse(crispPerf.getBoolean("disableWebGlAntialias"))

            val bridgeJs = File("src/main/assets/folia/folia-spatial-bridge.js").readText()
            val runtimeJs = File("src/main/assets/folia/folium-stage-runtime.js").readText()
            assertTrue(
                "Bridge DPR getter must apply mod perf DPR during background-mod execution",
                bridgeJs.contains("window.__foliumModExecDepth > 0"),
            )
            assertTrue(
                "Stage runtime must sync __foliumModExecDepth, clamp WebGL2 multisample FBOs, and guard null maxDpr against Number(null)===0",
                runtimeJs.contains("window.__foliumModExecDepth") &&
                    runtimeJs.contains("renderbufferStorageMultisample") &&
                    runtimeJs.contains("parseOptionalDprCap") &&
                    !runtimeJs.contains("isFinite(Number(maxDprOverride))"),
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun claddaghStageCss_widensHorizontalBoundsBeyondOrbitRingAndRetractsWhenDrawerOpen() {
        val cssOpenStage = buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "claddagh",
            spatialSplitDecor = true,
            stageWidthDp = 1272f,
            stageHeightDp = 676f,
            windowWidthDp = 1380f,
            windowHeightDp = 790f,
            stageStartDp = 54f,
            stageTopDp = 30f,
            stageEndDp = 54f,
            stageBottomDp = 84f,
            stageSceneMode = FoliaStageSceneMode.NONE,
        )
        assertTrue(cssOpenStage.contains(".overflow-hidden { overflow: visible !important; }"))
        assertTrue(cssOpenStage.contains("clip-path: none !important;"))

        val cssDrawerOpen = buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "claddagh",
            spatialSplitDecor = true,
            stageWidthDp = 900f,
            stageHeightDp = 676f,
            windowWidthDp = 1380f,
            windowHeightDp = 790f,
            stageStartDp = 54f,
            stageTopDp = 30f,
            stageEndDp = 426f,
            stageBottomDp = 84f,
            stageSceneMode = FoliaStageSceneMode.NONE,
        )
        assertTrue(cssDrawerOpen.contains("clip-path: inset(-96px -44px -96px -96px) !important;"))
    }

    @Test
    fun bravaisRestHoverTileZ_liftsSubtlyAheadOfWallWithoutCrossingSpineOrChrome() {
        val z0 = computeRestHoverTileZDp(col = 0, row = 0, slotIndex = 0)
        val z1 = computeRestHoverTileZDp(col = 0, row = 0, slotIndex = 1)
        val z2 = computeRestHoverTileZDp(col = 1, row = 0, slotIndex = 0)
        assertTrue(z0 >= ICE_SKATE_WALL_Z_DP + ICE_SKATE_REST_HOVER_Z_LIFT_DP)
        assertTrue(z0 < 7.0f) // strictly behind Collection Spine (7.5.dp) and chrome (8.5.dp)
        assertTrue(z1 < 7.0f)
        assertTrue(z0 != z1) // adjacent slots separated by checkerboard Z micro-epsilon
        assertTrue(z0 != z2) // adjacent columns separated by checkerboard Z micro-epsilon
    }

    @Test
    fun foliaSpaceManifestExtension_parsesPersistsAndClampsSafely() {
        val dir = Files.createTempDirectory("folium_pico_ext").toFile()
        try {
            val store = FoliumVisualModStore(dir)
            val zip = File(dir, "pico-mod.zip")
            writeZip(
                zip,
                mapOf(
                    "mod.json" to """
                        {
                          "folium": 2,
                          "id": "pico-star-lyrics",
                          "name": "星轨诗篇",
                          "version": "1.0.0",
                          "author": "Community",
                          "client": "client.mjs",
                          "foliaSpace": {
                            "specVersion": 1,
                            "picoOptimized": true,
                            "spatialMode": "dual-plane",
                            "companionSupported": true,
                            "recommendedPerfTier": "balanced",
                            "maxDpr": 1.4,
                            "safeMarginPct": 10,
                            "sceneAsset": "assets/stage.usdz"
                          }
                        }
                    """.trimIndent(),
                    "client.mjs" to "export default function activate() {}",
                    "assets/stage.usdz" to "stub",
                ),
            )
            val manifest = store.installFromZipFile(zip).getOrThrow()
            val meta = manifest.foliaSpace
            assertTrue(meta != null)
            assertEquals(1, meta!!.specVersion)
            assertTrue(meta.picoOptimized)
            assertEquals(FoliumSpatialMode.DUAL_PLANE, meta.spatialMode)
            assertEquals(true, meta.companionSupported)
            assertEquals("balanced", meta.recommendedPerfTier)
            assertEquals(1.4f, meta.maxDpr!!, 1e-4f)
            assertEquals(10, meta.safeMarginPct)
            assertEquals("assets/stage.usdz", meta.sceneAsset)

            // Reject unsafe traversal sceneAsset silently while keeping valid fields
            val traversalMeta = FoliumVisualModStore.parseFoliaSpaceMeta(
                JSONObject("""{"picoOptimized":true,"maxDpr":4.0,"safeMarginPct":99,"sceneAsset":"../secret.usdz"}"""),
            )!!
            assertEquals(2.0f, traversalMeta.maxDpr!!, 1e-4f)
            assertEquals(20, traversalMeta.safeMarginPct)
            assertEquals(null, traversalMeta.sceneAsset)

            // Legacy mod without foliaSpace remains null and backward compatible
            val legacyZip = File(dir, "legacy-mod.zip")
            writeZip(
                legacyZip,
                mapOf(
                    "mod.json" to """{"folium":1,"id":"legacy-mod","name":"Legacy","version":"1.0.0","client":"client.mjs"}""",
                    "client.mjs" to "export default function activate() {}",
                ),
            )
            val legacy = store.installFromZipFile(legacyZip).getOrThrow()
            assertEquals(null, legacy.foliaSpace)

            // Surface override persists across reload and emits into bootstrap JSON
            store.setSurfaceOverride("legacy-mod", FoliumModSurfaceOverride.FORCE_OPAQUE)
            val reloaded = FoliumVisualModStore(dir)
            assertEquals(FoliumModSurfaceOverride.FORCE_OPAQUE, reloaded.getSurfaceOverrides()["legacy-mod"])
            val bootstrapObj = JSONObject(
                reloaded.buildBootstrapJson(visualModsEnabled = true, activeModVizId = null, activeModBgId = null),
            )
            val modsArr = bootstrapObj.getJSONArray("mods")
            var foundPico = false
            var foundLegacyOv = false
            for (i in 0 until modsArr.length()) {
                val mObj = modsArr.getJSONObject(i)
                if (mObj.getString("id") == "pico-star-lyrics") {
                    foundPico = mObj.getJSONObject("foliaSpace").getBoolean("picoOptimized")
                }
                if (mObj.getString("id") == "legacy-mod") {
                    foundLegacyOv = mObj.getString("surfaceOverride") == "opaque"
                }
            }
            assertTrue(foundPico)
            assertTrue(foundLegacyOv)

            // Uninstall cleans up persisted surface override
            assertTrue(reloaded.uninstallMod("legacy-mod"))
            assertFalse(reloaded.getSurfaceOverrides().containsKey("legacy-mod"))

            // Built-in samples carry foliaSpace v1 metadata
            val samples = reloaded.installBuiltInSamples()
            val aurora = samples.first { it.id == FoliumVisualModStore.SAMPLE_AURORA_ID }
            assertTrue(aurora.foliaSpace?.picoOptimized == true)
            assertEquals(FoliumSpatialMode.TRANSPARENT_LAYER, aurora.foliaSpace?.spatialMode)
            assertEquals(true, aurora.foliaSpace?.companionSupported)
            assertEquals(1.5f, aurora.foliaSpace?.maxDpr!!, 1e-4f)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun foliaSpaceCapabilityResolver_enforcesPrecedenceAndDprCap() {
        val opaqueMeta = FoliumPicoSpatialMeta(
            picoOptimized = true,
            spatialMode = FoliumSpatialMode.OPAQUE_STAGE,
            maxDpr = 1.2f,
        )
        val dualMeta = FoliumPicoSpatialMeta(
            picoOptimized = true,
            spatialMode = FoliumSpatialMode.DUAL_PLANE,
            companionSupported = true,
        )
        val transparentNoComp = FoliumPicoSpatialMeta(
            picoOptimized = true,
            spatialMode = FoliumSpatialMode.TRANSPARENT_LAYER,
            companionSupported = false,
        )

        // Spatial mode overrides runtime hostLayers.background
        assertFalse(FoliumSpatialCapabilityResolver.allowsHostBackground(true, opaqueMeta))
        assertFalse(FoliumSpatialCapabilityResolver.supportsCompanion(true, opaqueMeta))
        assertTrue(FoliumSpatialCapabilityResolver.allowsHostBackground(false, dualMeta))
        assertTrue(FoliumSpatialCapabilityResolver.supportsCompanion(false, dualMeta))

        // Explicit companionSupported overrides spatialMode default
        assertTrue(FoliumSpatialCapabilityResolver.allowsHostBackground(true, transparentNoComp))
        assertFalse(FoliumSpatialCapabilityResolver.supportsCompanion(true, transparentNoComp))

        // User manual override beats both manifest and runtime flags
        assertTrue(
            FoliumSpatialCapabilityResolver.allowsHostBackground(
                registeredHostBackground = false,
                meta = opaqueMeta,
                override = FoliumModSurfaceOverride.FORCE_TRANSPARENT,
            ),
        )
        assertTrue(
            FoliumSpatialCapabilityResolver.supportsCompanion(
                registeredHostBackground = false,
                meta = opaqueMeta,
                override = FoliumModSurfaceOverride.FORCE_TRANSPARENT,
            ),
        )
        assertFalse(
            FoliumSpatialCapabilityResolver.allowsHostBackground(
                registeredHostBackground = true,
                meta = dualMeta,
                override = FoliumModSurfaceOverride.FORCE_OPAQUE,
            ),
        )
        assertFalse(
            FoliumSpatialCapabilityResolver.supportsCompanion(
                registeredHostBackground = true,
                meta = dualMeta,
                override = FoliumModSurfaceOverride.FORCE_OPAQUE,
            ),
        )

        // Legacy fallback without foliaSpace
        assertTrue(FoliumSpatialCapabilityResolver.allowsHostBackground(true, null))
        assertFalse(FoliumSpatialCapabilityResolver.allowsHostBackground(false, null))

        // maxDpr clamping
        assertEquals(1.0f, FoliumSpatialCapabilityResolver.effectiveDpr(1.0f, opaqueMeta), 1e-4f)
        assertEquals(1.2f, FoliumSpatialCapabilityResolver.effectiveDpr(2.0f, opaqueMeta), 1e-4f)
        assertEquals(2.0f, FoliumSpatialCapabilityResolver.effectiveDpr(2.0f, null), 1e-4f)
    }
}
