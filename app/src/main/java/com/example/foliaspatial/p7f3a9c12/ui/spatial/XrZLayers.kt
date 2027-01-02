package com.example.foliaspatial.p7f3a9c12.ui.spatial

/**
 * Single-source-of-truth monotonic XR Z-plane registry (in dp) for the Explore Wall & Collection
 * chrome inside PICO OS 6 `Form.Planar` `[0..640dp]`.
 *
 * Strictly monotonic ordering invariant:
 * `WALL_BASE < WALL_HOVER_RESPONDER_BASE < WALL_HOVER_TRIGGER < WALL_COLLECTION_SPINE
 *  < WALL_EXPANDED_CARD_MAX < WALL_EXPANDED_ACTIONS_MAX < WALL_CHROME_BARS
 *  < WALL_POPOVER < WALL_TOAST < WALL_DRAWER < WALL_DRAWER_POPOVER
 *  < WALL_MODAL_SETTINGS < WALL_MODAL_QR`
 *
 * Placing [WALL_CHROME_BARS] (`32.dp`) strictly ahead of [WALL_EXPANDED_ACTIONS_MAX] (`28.2.dp`)
 * guarantees edge-expanded `6×6` focus posters can never intercept 3D raycasts aimed at Top/Bottom
 * bars or Offscreen Spine Quick-Nav pills.
 */
internal object XrZLayers {
    const val WALL_BASE = 4.0f
    const val WALL_HOVER_RESPONDER_BASE = 5.55f // collision-free graph-colored range up to 6.99f
    const val WALL_HOVER_TRIGGER = 7.22f
    const val WALL_COLLECTION_SPINE = 7.5f
    const val WALL_SEAM_BUTTONS = 15.5f // +8.dp tactile lift for discrete buttons on Collection & Artist seams
    const val WALL_COLLECTION_TITLE = 18.5f // +11.dp stereo relief above Collection Spine
    const val WALL_ARTIST_HERO_WORD = 18.5f // +11.dp stereo popout for Artist Top-3 bold keywords
    const val WALL_ARTIST_TITLE = 21.5f // +14.dp stereo relief above Artist Poster
    const val WALL_EXPANDED_CARD_MAX = 26.0f // WALL_BASE + 22f magnetic lift
    const val WALL_EXPANDED_ACTIONS_MAX = 28.2f
    const val WALL_CHROME_BARS = 32.0f // Top Bar, Bottom Bar, Offscreen Spine Quick-Nav Pills
    const val WALL_POPOVER = 36.0f // Queue / Playlist Picker popovers
    const val WALL_TOAST = 40.0f
    const val WALL_DRAWER = 42.0f
    const val WALL_DRAWER_POPOVER = 44.0f
    const val WALL_MODAL_SETTINGS = 46.0f
    const val WALL_MODAL_QR = 48.0f
}
