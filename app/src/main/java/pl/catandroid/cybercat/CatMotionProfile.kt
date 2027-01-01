package pl.catandroid.cybercat

data class CatMotionProfile(
    val title: String,
    val walkSpeed: Float,
    val gaitFrequency: Float,
    val strideScale: Float,
    val headTilt: Float,
    val tailEnergy: Float,
    val idleSway: Float,
    val bounceScale: Float
) {
    companion object {
        fun from(personality: CatPersonality): CatMotionProfile = when {
            personality.confidence < 35 -> CatMotionProfile(
                "Ostrożny i delikatny", 0.78f, 0.88f, 0.72f, 1.22f, 0.78f, 0.78f, 0.82f
            )
            personality.playfulness >= 70 -> CatMotionProfile(
                "Sprężysty i figlarny", 1.12f, 1.18f, 1.24f, 0.96f, 1.22f, 1.12f, 1.28f
            )
            personality.curiosity >= 70 -> CatMotionProfile(
                "Ciekawski odkrywca", 1.02f, 1.08f, 0.92f, 1.34f, 1.02f, 1.02f, 0.98f
            )
            personality.independence >= 70 -> CatMotionProfile(
                "Pewny samotny wędrowiec", 1.16f, 1.12f, 1.06f, 0.92f, 0.98f, 0.92f, 1.04f
            )
            personality.trust >= 70 -> CatMotionProfile(
                "Spokojny i towarzyski", 0.96f, 0.94f, 0.90f, 0.92f, 0.90f, 1.12f, 0.90f
            )
            else -> CatMotionProfile(
                "Zrównoważony", 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f
            )
        }
    }
}
