package pl.catandroid.cybercat

object CatDialogue {
    fun message(state: PetState.Snapshot, catName: String = "Kotek"): String {
        val name = catName.trim().ifBlank { "Kotek" }
        val line = when {
            state.sleeping -> "Ciii... robię sobie drzemkę. Zaraz znów będę gotowy do przygód."
            state.hunger >= 78 -> "Miau... moja miseczka chyba woła mnie po imieniu."
            state.energy <= 22 -> "Moje baterie trochę mrugają. Przyda mi się odpoczynek."
            state.happiness <= 25 -> "Może chwila wspólnej zabawy albo spokojnego głaskania?"
            state.affection <= 25 -> "Chętnie pobędę bliżej. Spokojne głaskanie mile widziane."
            else -> when (state.personality.favoriteAction) {
                "pet", "cheek", "back" -> "Lubię, kiedy poświęcasz mi chwilę. Mr-r-r."
                "play", "chase", "tickle" -> "Mam ochotę na małą przygodę. Gonimy światełko?"
                "feed" -> "Zaglądam do miseczki... tak tylko kontrolnie!"
                "ear", "boop", "tail" -> "Co to za nowość? Muszę to dokładnie zbadać."
                "belly" -> "Czuję się coraz pewniej. Ale brzuszek to delikatna sprawa!"
                "greet" -> "Lubię nasze małe powitania. Miau!"
                "praise" -> "Mrr! Miło usłyszeć coś dobrego."
                "quiet" -> "Spokojna chwila obok Ciebie? To brzmi dobrze."
                else -> when (state.mood) {
                    CatMood.EXCITED, CatMood.JOY -> "Ale mam dziś energię! Zróbmy coś ciekawego."
                    CatMood.CURIOUS, CatMood.SURPRISED, CatMood.AMAZED -> "Mmm? Co tam się dzieje? Już sprawdzam."
                    CatMood.LOVE, CatMood.CALM -> "Dobrze mi tutaj. Posiedzę sobie obok Ciebie."
                    CatMood.SHY, CatMood.FEAR -> "Daj mi chwilkę. Najpierw rozejrzę się po okolicy."
                    CatMood.BORED -> "Trochę mi się nudzi. Może wymyślimy zabawę?"
                    CatMood.SLEEPY -> "Jeszcze tylko chwilka odpoczynku..."
                    else -> "Miau! Obserwuję świat i uczę się nowych rzeczy."
                }
            }
        }
        return "$name: $line"
    }

    fun favoriteSummary(profile: CatPersonality): String =
        if (profile.favoriteActionCount <= 0) "Kotek dopiero poznaje Twoje gesty."
        else "Najczęściej: \${profile.favoriteActionTitle().lowercase()} (\${profile.favoriteActionCount} razy)."
}
