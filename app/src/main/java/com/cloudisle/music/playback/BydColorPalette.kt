package com.cloudisle.music.playback

/** BYD 127-color ambient palette (COLORS127R/G/B, colorConfig=6). Index 0 = BYD color 1. */
object BydColorPalette {
    private val COLORS = intArrayOf(
        -2128385, -2594305, -2993153, -3131137, -5168163, -6140457, -7647261, -7724807, -9091880, -10733093,
        -12246816, -16767764, -15123713, -14525186, -16615432, -16741378, -13201156, -13985282, -16735234, -16603137,
        -15094273, -15944964, -16468750, -16074765, -16530705, -16658447, -16590860, -16589826, -14491650, -12261122,
        -16584452, -16646401, -13041666, -15073794, -16646913, -12256258, -8978690, -7274757, -7340044, -6225931,
        -7602183, -9043972, -7995402, -6422535, -5570576, -5570586, -5570596, -5702960, -6884672, -8456518,
        -9506895, -9507167, -13439594, -13898370, -15341992, -15146958, -11275772, -9766103, -7012541, -5571736,
        -4130425, -3605107, -2950536, -2098828, -1638540, -15138956, -458867, -613, -131178, -889,
        -2666, -7540, -72057, -69498, -199288, -66427, -126, -198042, -197532, -197041,
        -945, -197547, -198035, -2476, -69120, -333824, -863932, -931554, -934615, -935628,
        -806069, -415675, -286645, -289205, -292021, -293299, -295090, -230577, -297137, -36273,
        -37810, -46258, -51634, -65464, -62382, -55965, -378767, -575366, -373894, -42883,
        -236153, -167542, -31335, -24657, -13870, -1, -262145, -786689, -1310977, -1376769,
        -2491649, -3540993, -4982017, -5310209, -6818305, -9047297, -10096385,
    )

    fun rgbAt(colorNumber: Int): Int = COLORS[(colorNumber - 1).coerceIn(0, COLORS.size - 1)]

    private fun luminance(c: Int): Float =
        ((c shr 16 and 0xff) * 0.2126f + (c shr 8 and 0xff) * 0.7152f + (c and 0xff) * 0.0722f)

    /** Same hue as the accent, but pick a palette color with the requested brightness factor. */
    fun nearestWithBrightness(argb: Int, factor: Float): Int {
        val ah = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, ah)
        val targetLum = (luminance(argb) * factor).coerceIn(0f, 255f)
        var best = -1
        var bestScore = Float.MAX_VALUE
        COLORS.forEachIndexed { index, c ->
            val ch = FloatArray(3)
            android.graphics.Color.colorToHSV(c, ch)
            var dh = kotlin.math.abs(ch[0] - ah[0])
            if (dh > 180f) dh = 360f - dh
            if (ah[1] >= 0.02f && dh > 28f) return@forEachIndexed
            val score = kotlin.math.abs(luminance(c) - targetLum)
            if (score < bestScore) { bestScore = score; best = index }
        }
        return if (best >= 0) best + 1 else nearest(argb)
    }

    /** 0 = 同色相里最暗，1 = 同色相里最亮；保证对比能吃到该色相色表的两端。 */
    fun nearestAtLuminancePosition(argb: Int, position: Float): Int {
        val ah = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, ah)
        val candidates = ArrayList<Int>()
        COLORS.forEachIndexed { index, c ->
            val ch = FloatArray(3)
            android.graphics.Color.colorToHSV(c, ch)
            var dh = kotlin.math.abs(ch[0] - ah[0])
            if (dh > 180f) dh = 360f - dh
            if (ah[1] < 0.02f || dh <= 28f) candidates.add(index)
        }
        if (candidates.isEmpty()) return nearest(argb)
        val lums = candidates.map { luminance(COLORS[it]) }
        val lo = lums.minOrNull() ?: 0f
        val hi = lums.maxOrNull() ?: 255f
        val target = lo + (hi - lo) * position.coerceIn(0f, 1f)
        var best = candidates.first()
        var bestScore = Float.MAX_VALUE
        candidates.forEach { index ->
            val score = kotlin.math.abs(luminance(COLORS[index]) - target)
            if (score < bestScore) { bestScore = score; best = index }
        }
        return best + 1
    }

    fun nearest(argb: Int): Int {
        val r = (argb shr 16) and 0xff
        val g = (argb shr 8) and 0xff
        val b = argb and 0xff
        var best = 0
        var bestDistance = Int.MAX_VALUE
        COLORS.forEachIndexed { index, c ->
            val cr = (c shr 16) and 0xff
            val cg = (c shr 8) and 0xff
            val cb = c and 0xff
            val dr = r - cr
            val dg = g - cg
            val db = b - cb
            val d = dr * dr * 3 + dg * dg * 4 + db * db * 2
            if (d < bestDistance) { bestDistance = d; best = index }
        }
        return best + 1
    }
}
