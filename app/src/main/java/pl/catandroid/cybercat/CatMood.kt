package pl.catandroid.cybercat

enum class CatMood(val title: String) {
    JOY("Radość"), SAD("Smutek"), ANGRY("Złość"), FEAR("Strach"),
    CALM("Spokój"), DETERMINED("Determinacja"), EMBARRASSED("Zakłopotanie"),
    AMAZED("Zachwyt"), PROUD("Duma"), SHY("Wstyd"), BORED("Nuda"),
    EXCITED("Podekscytowanie"), SURPRISED("Zaskoczenie"), LOVE("Miłość"),
    CURIOUS("Ciekawość"), SLEEPY("Senność");

    companion object {
        fun fromName(name: String?): CatMood = entries.firstOrNull { it.name == name } ?: CALM
    }
}
