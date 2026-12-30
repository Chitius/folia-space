package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingType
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
}
