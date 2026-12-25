package com.example.ui.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import com.example.R

/**
 * Pre-decoded, cached Nano Banana artwork bitmaps used by the 60fps Canvas world renderer.
 */
class GameArtAssets(
    val terrainReal: ImageBitmap,
    val terrainShadow: ImageBitmap,
    val terrainDual: ImageBitmap,
    val charReal: ImageBitmap,
    val charShadow: ImageBitmap,
    val portalRift: ImageBitmap,
    val shardRelic: ImageBitmap,
    val hazardCreature: ImageBitmap,
    val hazardOrb: ImageBitmap,
    val hazardSpikes: ImageBitmap,
    val propGate: ImageBitmap
)

@Composable
fun rememberGameArtAssets(): GameArtAssets {
    val res = LocalContext.current.resources
    return remember(res) {
        GameArtAssets(
            terrainReal = ImageBitmap.imageResource(res, R.drawable.img_terrain_real),
            terrainShadow = ImageBitmap.imageResource(res, R.drawable.img_terrain_shadow),
            terrainDual = ImageBitmap.imageResource(res, R.drawable.img_terrain_dual),
            charReal = ImageBitmap.imageResource(res, R.drawable.img_char_real),
            charShadow = ImageBitmap.imageResource(res, R.drawable.img_char_shadow),
            portalRift = ImageBitmap.imageResource(res, R.drawable.img_portal_rift),
            shardRelic = ImageBitmap.imageResource(res, R.drawable.img_shard_relic),
            hazardCreature = ImageBitmap.imageResource(res, R.drawable.img_hazard_creature),
            hazardOrb = ImageBitmap.imageResource(res, R.drawable.img_hazard_orb),
            hazardSpikes = ImageBitmap.imageResource(res, R.drawable.img_hazard_spikes),
            propGate = ImageBitmap.imageResource(res, R.drawable.img_prop_gate)
        )
    }
}
