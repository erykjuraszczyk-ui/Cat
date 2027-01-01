package pl.catandroid.cybercat

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var moodText: TextView
    private lateinit var dialogueText: TextView
    private val needProgressBars = mutableMapOf<String, ProgressBar>()
    private val needValueLabels = mutableMapOf<String, TextView>()
    private lateinit var personalityText: TextView
    private lateinit var memoryText: TextView
    private lateinit var dailyRitualText: TextView
    private lateinit var voiceNameText: TextView
    private lateinit var voiceToggleButton: Button
    private lateinit var placesText: TextView
    private lateinit var worldSummaryText: TextView
    private lateinit var worldView: CatWorldView
    private lateinit var autonomyButton: Button
    private lateinit var profileDetailsText: TextView
    private lateinit var historyText: TextView
    private lateinit var relationshipSummaryText: TextView
    private lateinit var bondSummaryText: TextView
    private lateinit var diaryText: TextView
    private lateinit var careText: TextView
    private var currentGreeting: String? = null
    private var greetingExpiresAt = 0L
    private var pendingStart=false
    private var lastWorldAutonomySyncAt = 0L
    private val uiHandler=Handler(Looper.getMainLooper())
    private val refreshTask=object:Runnable {
        override fun run() { refreshDashboard(); uiHandler.postDelayed(this,2_500L) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=Color.rgb(8,13,24)
        window.navigationBarColor=Color.rgb(8,13,24)
        buildDashboard()
        refreshDashboard()
    }

    override fun onResume() {
        super.onResume()
        publishDashboardVisibility(true)
        if (pendingStart) {
            pendingStart=false
            if (Settings.canDrawOverlays(this)) startPetService()
            else Toast.makeText(this,"Nakładka nie została włączona.",Toast.LENGTH_LONG).show()
        }
        CatBondMemory.notePanelSession(this)
        currentGreeting = CatRelationshipMemory.onPresence(this)
        greetingExpiresAt = if (currentGreeting != null) {
            System.currentTimeMillis() + GREETING_DISPLAY_MS
        } else {
            0L
        }
        refreshDashboard()
        uiHandler.removeCallbacks(refreshTask); uiHandler.post(refreshTask)
    }

    override fun onPause() { uiHandler.removeCallbacks(refreshTask); super.onPause() }

    override fun onStop() {
        publishDashboardVisibility(false)
        super.onStop()
    }

    private fun publishDashboardVisibility(visible: Boolean) {
        getSharedPreferences(PetOverlayService.PREFS_UI, MODE_PRIVATE).edit()
            .putBoolean(PetOverlayService.KEY_DASHBOARD_VISIBLE, visible)
            .apply()
        sendBroadcast(
            Intent(if (visible) PetOverlayService.ACTION_DASHBOARD_VISIBLE
                   else PetOverlayService.ACTION_DASHBOARD_HIDDEN)
                .setPackage(packageName)
        )
    }

    private fun buildDashboard() {
        val scroll=ScrollView(this).apply { setBackgroundColor(Color.rgb(8,13,24)) }
        val column=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(20),dp(28),dp(20),dp(28))
        }
        scroll.addView(column); setContentView(scroll)

        val title=TextView(this).apply {
            text="CYBER KOTEK"; textSize=29f; setTextColor(0xFF3EE7F8.toInt())
            typeface=Typeface.create("sans-serif-black",Typeface.BOLD); letterSpacing=0.12f
        }
        column.addView(title)
        val subtitle=label("TWÓJ MAŁY, CYBERNETYCZNY TOWARZYSZ",11f,0xFF8A9BB4.toInt())
        subtitle.setPadding(0,dp(5),0,dp(22)); column.addView(subtitle)

        val hero=card()
        statusText=label("Kotek jest wyłączony",16f,Color.WHITE)
        statusText.typeface=Typeface.DEFAULT_BOLD
        moodText=label("Nastrój: Spokój • Zachowanie: Odpoczywa",14f,0xFF35E9F8.toInt())
        dialogueText=label("",13f,0xFFFFD6F4.toInt()).apply {
            typeface=Typeface.create("sans-serif",Typeface.ITALIC)
        }
        personalityText=label("",12f,0xFF9AB0C8.toInt())
        memoryText=label("",11f,0xFF6D88A4.toInt())
        dailyRitualText=label("",11f,0xFF8A9BB4.toInt())
        hero.addView(statusText); hero.addView(moodText,marginTop(8))
        hero.addView(dialogueText,marginTop(10))
        hero.addView(personalityText,marginTop(10))
        hero.addView(memoryText,marginTop(6))
        hero.addView(dailyRitualText,marginTop(8))
        column.addView(hero,marginBottom(14))

        val needsCard = card()
        needsCard.addView(label("POTRZEBY I WIĘŹ",12f,0xFF8A9BB4.toInt()).apply {
            typeface=Typeface.DEFAULT_BOLD
        },marginBottom(10))
        val needRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addNeedMeter(needRows,"hunger","Głód")
        addNeedMeter(needRows,"energy","Energia")
        addNeedMeter(needRows,"happiness","Radość")
        addNeedMeter(needRows,"affection","Więź")
        needsCard.addView(needRows)
        column.addView(needsCard,marginBottom(14))

        val placesCard = card()
        placesCard.addView(label("ULUBIONE MIEJSCA NA EKRANIE",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(8))
        placesText = label("Kotek poznaje ekran podczas swoich spacerów.",13f,0xFFD6E0EE.toInt())
        placesCard.addView(placesText)
        column.addView(placesCard,marginBottom(14))

        val worldCard = card()
        worldCard.addView(label("CYBER CAT WORLD",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(8))
        worldView = CatWorldView(this).apply {
            room = CatWorldMemory.lastRoom(this@MainActivity)
            focusOnSpot(CatWorldMemory.lastSpot(this@MainActivity))
            favoriteSpot = CatWorldMemory.favoriteSpot(this@MainActivity)
            visitCounts = CatWorldMemory.visitCounts(this@MainActivity)
            onRoomSelected = { selectedRoom ->
                CatWorldMemory.recordRoomVisit(this@MainActivity, selectedRoom)
                worldSummaryText.text = CatWorldMemory.summary(this@MainActivity)
                Toast.makeText(this@MainActivity, "Nowa lokacja: ${selectedRoom.title}", Toast.LENGTH_SHORT).show()
            }
            onSpotSelected = { spot -> handleWorldSpot(spot) }
            contentDescription = "Cyber Cat Universe. Trzy lokacje: sypialnia, pokój zabaw i ogród. W każdej dotknij obiektu, aby wywołać reakcję kotka."
        }
        worldCard.addView(worldView,LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,dp(236)
        ))
        worldSummaryText = label(CatWorldMemory.summary(this),12f,0xFF9AB0C8.toInt())
        worldCard.addView(worldSummaryText,marginTop(8))
        worldCard.addView(label(
            "Przełącz lokację paskiem u góry: Sypialnia, Pokój zabaw lub Ogród. Kotek płynnie przechodzi między scenami. Dotykaj przedmiotów, aby karmić, odpoczywać, bawić się, gonić motyla i poznawać zapachy kwiatów.",
            11f,0xFF71859F.toInt()
        ),marginTop(6))
        autonomyButton = button("",0xFF17394A.toInt()) {
            val enabled = !CatWorldAutonomy.isEnabled(this)
            CatWorldAutonomy.setEnabled(this, enabled)
            refreshDashboard()
            Toast.makeText(
                this,
                if (enabled) "Samodzielne wyprawy włączone." else "Samodzielne wyprawy wyłączone.",
                Toast.LENGTH_SHORT
            ).show()
        }
        worldCard.addView(autonomyButton,marginTop(10))
        column.addView(worldCard,marginBottom(14))

        val profileCard = card()
        profileCard.addView(label("PROFIL CHARAKTERU",12f,0xFF8A9BB4.toInt()).apply {
            typeface=Typeface.DEFAULT_BOLD
        })
        profileDetailsText = label("",13f,0xFFD6E0EE.toInt()).apply {
            setPadding(0,dp(9),0,dp(12))
        }
        profileCard.addView(profileDetailsText)
        profileCard.addView(label("OSTATNIE INTERAKCJE",12f,0xFF8A9BB4.toInt()).apply {
            typeface=Typeface.DEFAULT_BOLD
        },marginBottom(6))
        historyText = label("Brak zapisanych interakcji.",12f,0xFF9AB0C8.toInt())
        profileCard.addView(historyText,marginBottom(10))
        profileCard.addView(button("WYCZYŚĆ HISTORIĘ",0xFF263044.toInt()) {
            CatPersonalityMemory.clearHistory(this)
            refreshDashboard()
            Toast.makeText(this,"Historia interakcji wyczyszczona.",Toast.LENGTH_SHORT).show()
        })
        column.addView(profileCard,marginBottom(14))

        val relationshipCard = card()
        relationshipCard.addView(label("WIĘŹ I WSPÓLNE RYTUAŁY",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(8))
        relationshipSummaryText = label(CatRelationshipMemory.summary(this),12f,0xFFD6E0EE.toInt())
        relationshipCard.addView(relationshipSummaryText,marginBottom(10))
        relationshipCard.addView(button("☀  PRZYWITAJ KOTKA",0xFF17394A.toInt()) {
            PetState.act(this, "greet")
            currentGreeting = "Miau! Nasze powitanie zawsze poprawia mi humor."
            greetingExpiresAt = System.currentTimeMillis() + GREETING_DISPLAY_MS
            refreshDashboard()
        },marginBottom(7))
        addButtonRow(relationshipCard,
            "✧  Pochwal" to { PetState.act(this, "praise"); refreshDashboard() },
            "♡  Spokojna chwila" to { PetState.act(this, "quiet"); refreshDashboard() })
        column.addView(relationshipCard,marginBottom(14))

        val bondCard = card()
        bondCard.addView(label("WIĘŹ I OPIEKA",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(8))
        bondSummaryText = label("",12f,0xFFD6E0EE.toInt())
        bondCard.addView(bondSummaryText,marginBottom(8))
        careText = label("",12f,0xFFFFD6F4.toInt())
        bondCard.addView(careText,marginBottom(8))
        bondCard.addView(button("☕  Robię przerwę od ekranu",0xFF17394A.toInt()) {
            CatBondMemory.recordCareBreak(this)
            Toast.makeText(this,"Dobra decyzja. Kotek poczeka na macie.",Toast.LENGTH_SHORT).show()
            refreshDashboard()
        },marginBottom(10))
        bondCard.addView(label("DZIENNIK KOTKA",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(6))
        diaryText = label("Dziennik jeszcze pusty — wspólne chwile zaczną go wypełniać.",12f,0xFF9AB0C8.toInt())
        bondCard.addView(diaryText,marginBottom(10))
        bondCard.addView(button("WYCZYŚĆ DZIENNIK",0xFF263044.toInt()) {
            CatBondMemory.clearDiary(this)
            refreshDashboard()
            Toast.makeText(this,"Dziennik wyczyszczony. Więź zostaje bez zmian.",Toast.LENGTH_SHORT).show()
        })
        column.addView(bondCard,marginBottom(14))

        val voiceCard = card()
        voiceCard.addView(label("IMIĘ I GŁOS KOTKA",12f,0xFF8A9BB4.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
        },marginBottom(8))
        voiceNameText = label("Imię: " + CatVoiceEngine.catName(this),13f,0xFFD6E0EE.toInt())
        voiceCard.addView(voiceNameText,marginBottom(8))
        voiceCard.addView(button("Zmień imię",0xFF17394A.toInt()) {
            showCatNameDialog()
        },marginBottom(7))
        voiceCard.addView(button("Zawołaj " + CatVoiceEngine.catName(this),0xFF26314B.toInt()) {
            val name = CatVoiceEngine.catName(this)
            PetState.act(this,"greet")
            currentGreeting = "$name! Już jestem. Miau!"
            greetingExpiresAt = System.currentTimeMillis() + GREETING_DISPLAY_MS
            refreshDashboard()
        },marginBottom(7))
        voiceToggleButton = button("",0xFF263044.toInt()) {
            CatVoiceEngine.setMuted(this,!CatVoiceEngine.isMuted(this))
            refreshDashboard()
        }
        voiceCard.addView(voiceToggleButton)
        column.addView(voiceCard,marginBottom(14))

        column.addView(button("▶  URUCHOM KOTKA",0xFF123D4B.toInt()) { requestOverlayAndStart() },marginBottom(8))
        column.addView(button("■  ZATRZYMAJ KOTKA",0xFF402235.toInt()) {
            stopService(Intent(this,PetOverlayService::class.java))
            Toast.makeText(this,"Kotek wrócił do swojej kryjówki.",Toast.LENGTH_SHORT).show()
            refreshDashboard()
        },marginBottom(18))

        val section=label("OPIEKA NAD KOTKIEM",12f,0xFF8A9BB4.toInt()).apply { typeface=Typeface.DEFAULT_BOLD }
        column.addView(section,marginBottom(8))
        addButtonRow(column,"🍣  Nakarm" to { PetState.act(this,"feed"); refreshDashboard() },
            "♡  Pogłaszcz" to { PetState.act(this,"pet"); refreshDashboard() })
        addButtonRow(column,"✦  Pobaw się" to { PetState.act(this,"play"); refreshDashboard() },
            "☾  Drzemka / pobudka" to { PetState.act(this,"sleep"); refreshDashboard() })
        column.addView(button("◎  BAW SIĘ W CHOWANEGO",0xFF26314B.toInt()) {
            val state = PetState.snapshot(this)
            when {
                !Settings.canDrawOverlays(this) -> {
                    Toast.makeText(this,"Najpierw włącz nakładkę Cyber Kotka.",Toast.LENGTH_LONG).show()
                    requestOverlayAndStart()
                }
                state.sleeping -> Toast.makeText(this,"Kotek teraz śpi. Obudź go przed zabawą.",Toast.LENGTH_LONG).show()
                state.energy < 28 || state.hunger >= 78 ->
                    Toast.makeText(this,"Kotek potrzebuje najpierw odpoczynku lub posiłku.",Toast.LENGTH_LONG).show()
                else -> {
                    val intent = Intent(this,PetOverlayService::class.java)
                        .setAction(PetOverlayService.ACTION_START_HIDE_SEEK)
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
                    Toast.makeText(this,"Zamknij panel — kotek zacznie zabawę w chowanego.",Toast.LENGTH_LONG).show()
                }
            }
        },marginBottom(12))

        column.addView(label("WYBIERZ MIMIKĘ",12f,0xFF8A9BB4.toInt()).apply {
            typeface=Typeface.DEFAULT_BOLD; setPadding(0,dp(20),0,dp(8))
        })
        val spinner=Spinner(this)
        val adapter=ArrayAdapter(this,android.R.layout.simple_spinner_item,CatMood.entries.map { it.title })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter=adapter
        spinner.setSelection(CatMood.entries.indexOf(PetState.snapshot(this).mood))
        var first=true
        spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?)=Unit
            override fun onItemSelected(parent: AdapterView<*>?,view: View?,position: Int,id: Long) {
                if (first) { first=false; return }
                PetState.setMood(this@MainActivity,CatMood.entries[position]); refreshDashboard()
            }
        }
        column.addView(spinner,marginBottom(16))
        val note=label("Gesty: przeciągnij kotka, aby go przenieść; dotknij jednego z 12 miejsc, aby wywołać inną reakcję. Wzrok podąża za palcem tylko na powierzchni samego kotka, po czym łagodnie wraca do centrum. Ulubione interakcje wpływają na jego spontaniczne mikrozachowania. Podwójne stuknięcie uruchamia pogoń za światełkiem, a przytrzymanie otwiera panel.",12f,0xFF8797AE.toInt())
        column.addView(card().apply { addView(note) })
        column.addView(label("VERSION 2.4.0  •  OFFLINE FIRST  •  REDMAGIC 7",10f,0xFF50627B.toInt()).apply {
            gravity=Gravity.CENTER; setPadding(0,dp(22),0,0)
        })
    }

    private fun showCatNameDialog() {
        val editor = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine(true)
            hint = "Np. Pixel, Luna, Mruczek"
            setText(CatVoiceEngine.catName(this@MainActivity))
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Jak ma nazywać się kotek?")
            .setMessage("Imię będzie używane w dialogach i przy zawołaniu kotka.")
            .setView(editor)
            .setPositiveButton("Zapisz") { _, _ ->
                val savedName = CatVoiceEngine.setCatName(this,editor.text.toString())
                Toast.makeText(this,"Nowe imię: $savedName",Toast.LENGTH_SHORT).show()
                refreshDashboard()
            }
            .setNegativeButton("Anuluj",null)
            .show()
    }

    private fun requestOverlayAndStart() {
        if (Settings.canDrawOverlays(this)) { startPetService(); return }
        pendingStart=true
        Toast.makeText(this,"Włącz „Wyświetlanie nad innymi aplikacjami” dla Cyber Kotka.",Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
    }

    private fun startPetService() {
        if (Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED &&
            !getPreferences(MODE_PRIVATE).getBoolean("notification_permission_asked",false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("notification_permission_asked",true).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),REQUEST_NOTIFICATIONS)
            return
        }
        val intent=Intent(this,PetOverlayService::class.java)
        if (Build.VERSION.SDK_INT>=26) startForegroundService(intent) else startService(intent)
        Toast.makeText(this,"Cyber Kotek już wędruje po ekranie!",Toast.LENGTH_SHORT).show()
        refreshDashboard()
    }

    override fun onRequestPermissionsResult(code: Int,permissions: Array<out String>,results: IntArray) {
        super.onRequestPermissionsResult(code,permissions,results)
        if (code==REQUEST_NOTIFICATIONS && Settings.canDrawOverlays(this)) {
            val intent=Intent(this,PetOverlayService::class.java)
            if (Build.VERSION.SDK_INT>=26) startForegroundService(intent) else startService(intent)
        }
    }

    private fun handleWorldSpot(spot: CatWorldSpot) {
        val current = PetState.snapshot(this)
        val action = when (spot) {
            CatWorldSpot.BED -> "sleep"
            CatWorldSpot.BOWL -> "feed"
            CatWorldSpot.TOY -> {
                if (current.sleeping || current.energy < 20 || current.hunger >= 88) {
                    Toast.makeText(this,"Kotek potrzebuje najpierw odpoczynku lub posiłku.",Toast.LENGTH_SHORT).show()
                    return
                }
                "play"
            }
            CatWorldSpot.MAT -> {
                if (current.sleeping) {
                    Toast.makeText(this,"Kotek już odpoczywa. Dotknij legowiska, aby go obudzić.",Toast.LENGTH_SHORT).show()
                    return
                }
                "rest"
            }
            CatWorldSpot.SCRATCHER -> {
                if (current.sleeping || current.energy < 20 || current.hunger >= 88) {
                    Toast.makeText(this,"Kotek potrzebuje najpierw odpoczynku lub posiłku.",Toast.LENGTH_SHORT).show()
                    return
                }
                "play"
            }
            CatWorldSpot.BUTTERFLY -> {
                if (current.sleeping || current.energy < 20 || current.hunger >= 88) {
                    Toast.makeText(this,"Kotek potrzebuje najpierw odpoczynku lub posiłku.",Toast.LENGTH_SHORT).show()
                    return
                }
                "chase"
            }
            CatWorldSpot.FLOWER -> {
                if (current.sleeping) {
                    Toast.makeText(this,"Kotek śpi. Obudź go, aby poznawał ogród.",Toast.LENGTH_SHORT).show()
                    return
                }
                "sniff"
            }
        }
        CatWorldMemory.recordVisit(this, spot)
        PetState.act(this, action)
        worldSummaryText.text = CatWorldMemory.summary(this)
        worldView.favoriteSpot = CatWorldMemory.favoriteSpot(this)
        worldView.visitCounts = CatWorldMemory.visitCounts(this)
        refreshDashboard()
        val message = when (spot) {
            CatWorldSpot.BED -> if (current.sleeping) "Kotek się budzi." else "Kotek układa się na legowisku."
            CatWorldSpot.BOWL -> "Kotek zagląda do miseczki."
            CatWorldSpot.TOY -> "Zabawka uruchomiła kocią energię!"
            CatWorldSpot.MAT -> "Kotek odpoczywa na miękkiej macie."
            CatWorldSpot.SCRATCHER -> "Drapak! Kotek ostrzy pazurki i się bawi."
            CatWorldSpot.BUTTERFLY -> "Motyl zaprosił kotka do krótkiej gonitwy!"
            CatWorldSpot.FLOWER -> "Kotek poznaje zapachy ogrodu."
        }
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show()
    }

    private fun refreshDashboard() {
        if (!::statusText.isInitialized) return
        val s=PetState.snapshot(this)
        val uiPrefs = getSharedPreferences(PetOverlayService.PREFS_UI, MODE_PRIVATE)
        val serviceRunning = uiPrefs.getBoolean(PetOverlayService.KEY_SERVICE_RUNNING, false)
        val dashboardVisible = uiPrefs.getBoolean(PetOverlayService.KEY_DASHBOARD_VISIBLE, true)
        statusText.text = when {
            !Settings.canDrawOverlays(this) -> "Czeka na zgodę na nakładkę"
            !serviceRunning -> "Kotek odpoczywa — uruchom go, gdy będziesz gotowy"
            dashboardVisible -> "Kotek aktywny — schowany na czas panelu"
            else -> "Kotek spaceruje po ekranie"
        }
        moodText.text="Nastrój: " + s.mood.title + " • Zachowanie: " + s.behavior.title
        updateNeedMeter("hunger",s.hunger, "${s.hunger}/100", if (s.hunger >= 70) 0xFFFF6B6B.toInt() else 0xFF35E9F8.toInt())
        updateNeedMeter("energy",s.energy, "${s.energy}/100", if (s.energy <= 25) 0xFFFF7B9C.toInt() else 0xFF35E9F8.toInt())
        updateNeedMeter("happiness",s.happiness, "${s.happiness}/100", if (s.happiness <= 25) 0xFFFF7B9C.toInt() else 0xFFFF4AD9.toInt())
        updateNeedMeter("affection",s.affection, "${s.affection}/100", if (s.affection <= 25) 0xFFFF7B9C.toInt() else 0xFFFFD166.toInt())
        val profile = s.personality
        placesText.text = CatScreenMemory.summary(this)
        worldView.isSleeping = s.sleeping
        worldView.favoriteSpot = CatWorldMemory.favoriteSpot(this)
        worldView.visitCounts = CatWorldMemory.visitCounts(this)
        val autonomousVisitAt = CatWorldMemory.lastAutonomousVisitAt(this)
        if (autonomousVisitAt > lastWorldAutonomySyncAt) {
            lastWorldAutonomySyncAt = autonomousVisitAt
            worldView.room = CatWorldMemory.lastRoom(this)
            worldView.focusOnSpot(CatWorldMemory.lastSpot(this))
        }
        worldSummaryText.text = CatWorldMemory.summary(this)
        autonomyButton.text = if (CatWorldAutonomy.isEnabled(this)) {
            "✦ AUTONOMIA: WŁĄCZONA"
        } else {
            "Ⅱ AUTONOMIA: WYŁĄCZONA"
        }
        val greeting = currentGreeting
        val bondState = CatBondMemory.state(this)
        val bondLine = CatBondLogic.dialogueLine(bondState.level, CatVoiceEngine.catName(this))
        dialogueText.text = if (!greeting.isNullOrBlank() && System.currentTimeMillis() < greetingExpiresAt) {
            "„$greeting”"
        } else {
            currentGreeting = null
            // From bond level 3 the cat sometimes uses its unlocked personal lines.
            val useBondLine = bondLine != null && bondState.level.number >= 3 &&
                (System.currentTimeMillis() / 60_000L) % 3L == 0L
            "„" + (if (useBondLine) bondLine else CatDialogue.message(s,CatVoiceEngine.catName(this))) + "”"
        }
        bondSummaryText.text = CatBondMemory.summary(this)
        val careReminder = CatBondMemory.careReminder(this)
        careText.text = careReminder
            ?: "Opieka: po dłuższej sesji panelu kotek delikatnie przypomni o przerwie dla oczu."
        val diaryEntries = CatBondMemory.diaryEntries(this, 6)
        diaryText.text = if (diaryEntries.isEmpty()) {
            "Dziennik jeszcze pusty — wspólne chwile zaczną go wypełniać."
        } else {
            diaryEntries.joinToString("\n") { entry ->
                val minutesAgo = ((System.currentTimeMillis() - entry.timestamp) / 60_000L).coerceAtLeast(0L)
                val age = when {
                    minutesAgo < 1L -> "teraz"
                    minutesAgo < 60L -> "$minutesAgo min temu"
                    minutesAgo < 1_440L -> "${minutesAgo / 60L} godz. temu"
                    else -> "${minutesAgo / 1_440L} dni temu"
                }
                "• ${entry.text} — $age"
            }
        }
        relationshipSummaryText.text = CatRelationshipMemory.summary(this)
        dailyRitualText.text = CatDailyRitualMemory.summary(this) + "\n" +
            CatInteractionContextMemory.summary(this)
        voiceNameText.text = "Imię kotka: " + CatVoiceEngine.catName(this)
        voiceToggleButton.text = if (CatVoiceEngine.isMuted(this)) {
            "DŹWIĘKI: WYCISZONE"
        } else {
            "DŹWIĘKI: WŁĄCZONE"
        }
        personalityText.text = "Charakter: " + profile.archetype() + " • " + profile.bondTitle()
        profileDetailsText.text =
            "Ciekawość       " + bar(profile.curiosity) + "  " + profile.curiosity + "/100" +
            "\nZabawa           " + bar(profile.playfulness) + "  " + profile.playfulness + "/100" +
            "\nZaufanie         " + bar(profile.trust) + "  " + profile.trust + "/100" +
            "\nPewność siebie   " + bar(profile.confidence) + "  " + profile.confidence + "/100" +
            "\nSamodzielność    " + bar(profile.independence) + "  " + profile.independence + "/100" +
            "\nStyl ruchu: " + CatMotionProfile.from(profile).title +
            "\nUlubiona aktywność: " + profile.favoriteActionTitle() +
            (if (profile.favoriteActionCount > 0) " (${profile.favoriteActionCount} razy)" else " — poznaje preferencje") +
            "\nWażne wspomnienie: " + profile.bondMilestone
        memoryText.text = "Wspólne chwile: " + profile.totalInteractionCount + " • " +
            profile.petCount + " głaskań • " + profile.playCount + " zabaw • " + profile.feedCount + " posiłków"
        val history = CatPersonalityMemory.recentHistory(this, 5)
        historyText.text = if (history.isEmpty()) {
            "Brak zapisanych interakcji. Pogłaszcz lub nakarm kotka, aby rozpocząć pamiętnik."
        } else {
            history.joinToString("\n") { entry ->
                val minutesAgo = ((System.currentTimeMillis() - entry.timestamp) / 60_000L).coerceAtLeast(0L)
                val age = when {
                    minutesAgo < 1L -> "teraz"
                    minutesAgo < 60L -> "$minutesAgo min temu"
                    minutesAgo < 1_440L -> "${minutesAgo / 60L} godz. temu"
                    else -> "${minutesAgo / 1_440L} dni temu"
                }
                "• ${entry.title()} — $age"
            }
        }
    }

    private fun addNeedMeter(parent: LinearLayout, key: String, title: String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(label(title,12f,0xFFD6E0EE.toInt()),LinearLayout.LayoutParams(0,dp(22),1f))
        val value = label("—",11f,0xFF8A9BB4.toInt()).apply { gravity = Gravity.END }
        heading.addView(value)
        val bar = ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 50
            progressTintList = ColorStateList.valueOf(0xFF35E9F8.toInt())
            progressBackgroundTintList = ColorStateList.valueOf(0xFF29364A.toInt())
        }
        row.addView(heading)
        row.addView(bar,LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,dp(7)))
        parent.addView(row,marginBottom(10))
        needProgressBars[key] = bar
        needValueLabels[key] = value
    }

    private fun updateNeedMeter(key: String, value: Int, caption: String, tint: Int) {
        needProgressBars[key]?.progress = value.coerceIn(0,100)
        needProgressBars[key]?.progressTintList = ColorStateList.valueOf(tint)
        needValueLabels[key]?.text = caption
    }

    private fun bar(value: Int): String {
        val count=(value/20).coerceIn(0,5)
        return "●".repeat(count)+"○".repeat(5-count)
    }

    private fun addButtonRow(column: LinearLayout,a: Pair<String,()->Unit>,b: Pair<String,()->Unit>) {
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        row.addView(button(a.first,0xFF17283B.toInt(),a.second),
            LinearLayout.LayoutParams(0,dp(54),1f).apply { setMargins(0,0,dp(5),dp(8)) })
        row.addView(button(b.first,0xFF2C1D3A.toInt(),b.second),
            LinearLayout.LayoutParams(0,dp(54),1f).apply { setMargins(dp(5),0,0,dp(8)) })
        column.addView(row)
    }

    private fun card()=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(16),dp(16),dp(16))
        background=GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF172236.toInt(),0xFF101827.toInt())).apply {
            cornerRadius=dp(18).toFloat(); setStroke(dp(1),0xFF2C405B.toInt())
        }
    }

    private fun label(value: String,size: Float,color: Int)=TextView(this).apply {
        text=value; textSize=size; setTextColor(color); setLineSpacing(dp(3).toFloat(),1f)
    }

    private fun button(value: String,color: Int,action: ()->Unit)=Button(this).apply {
        text=value; textSize=13f; isAllCaps=false; setTextColor(Color.WHITE)
        background=GradientDrawable().apply {
            cornerRadius=dp(14).toFloat(); setColor(color); setStroke(dp(1),0xFF36536B.toInt())
        }
        setOnClickListener { action() }
    }

    private fun marginTop(v: Int)=LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin=dp(v) }
    private fun marginBottom(v: Int)=LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin=dp(v) }
    private fun dp(v: Int)=(v*resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_NOTIFICATIONS = 702
        private const val GREETING_DISPLAY_MS = 12_000L
    }
}
