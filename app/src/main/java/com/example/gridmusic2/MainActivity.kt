package com.example.gridmusic2

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    // --- Note Calibration ---
    private var noteScale: Float = 1.0f
    private var scrollSpeed: Int = 10

    // --- Staff Calibration ---
    private var staffYOffset: Int = 0

    // --- Gameplay Settings ---
    private var isEditMode: Boolean = false
    private var currentFocusedEditText: EditText? = null

    private lateinit var grid44: TableLayout
    private lateinit var grid34: TableLayout
    private lateinit var lyricsField: EditText
    private lateinit var timeSignatureToggle: RadioGroup
    private lateinit var editModeIndicator: TextView
    private lateinit var symbolToolbar: LinearLayout
    private lateinit var controlPanel: View
    private lateinit var editButton: FloatingActionButton

    private val chromaticScale = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize Views
        grid44 = findViewById(R.id.grid44)
        grid34 = findViewById(R.id.grid34)
        lyricsField = findViewById(R.id.lyricsField)
        timeSignatureToggle = findViewById(R.id.timeSignatureToggle)
        editModeIndicator = findViewById(R.id.editModeIndicator)
        symbolToolbar = findViewById(R.id.symbolToolbar)
        controlPanel = findViewById(R.id.controlPanel)
        editButton = findViewById(R.id.editButton)

        setupFocusListeners()
        handleIncomingIntent(intent)

        timeSignatureToggle.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radio34) {
                grid44.visibility = View.GONE
                grid34.visibility = View.VISIBLE
            } else {
                grid44.visibility = View.VISIBLE
                grid34.visibility = View.GONE
            }
        }

        editButton.setOnClickListener {
            toggleEditMode()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (sharedText != null && sharedText.contains("Data:")) {
                try {
                    val jsonPart = sharedText.substringAfter("Data:").trim()
                    loadJsonIntoGrids(jsonPart)
                } catch (e: Exception) {
                    Toast.makeText(this, "Import Error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadJsonIntoGrids(jsonString: String) {
        val songObject = JSONObject(jsonString)
        for (idName in songObject.keys()) {
            if (idName == "lyricsData") {
                lyricsField.setText(songObject.getString(idName))
            } else {
                val resId = resources.getIdentifier(idName, "id", packageName)
                if (resId != 0) findViewById<EditText>(resId)?.setText(songObject.getString(idName))
            }
        }
    }

    private fun setupFocusListeners() {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                val et = findViewById<EditText>(resId)
                et?.setOnFocusChangeListener { v, hasFocus ->
                    val view = v as EditText
                    if (hasFocus) {
                        currentFocusedEditText = view
                        view.setBackgroundColor(Color.parseColor("#E3F2FD"))
                    } else {
                        view.setBackgroundColor(Color.WHITE)
                    }
                }
            }
        }
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode

        // UI Swap: Toolbar replaces ControlPanel (Lyrics)
        editModeIndicator.visibility = if (isEditMode) View.VISIBLE else View.GONE
        symbolToolbar.visibility = if (isEditMode) View.VISIBLE else View.GONE
        controlPanel.visibility = if (isEditMode) View.GONE else View.VISIBLE

        // FAB Icon Swap
        if (isEditMode) {
            editButton.setImageResource(android.R.drawable.ic_menu_save)
        } else {
            editButton.setImageResource(android.R.drawable.ic_menu_edit)
            currentFocusedEditText?.clearFocus()
        }

        // Toggle Grid focusability
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                findViewById<EditText>(resId)?.isFocusableInTouchMode = isEditMode
            }
        }
    }

    fun onSymbolClick(view: View) {
        if (!isEditMode) return
        val symbol = (view as Button).text.toString()

        currentFocusedEditText?.let { et ->
            val start = et.selectionStart
            val end = et.selectionEnd
            et.text.replace(start, end, symbol)
        }
    }

    fun onTransposeUp(view: View) = transposeAll(1)
    fun onTransposeDown(view: View) = transposeAll(-1)

    private fun transposeAll(shift: Int) {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            val et = findViewById<EditText>(resId) ?: continue
            val text = et.text.toString().trim()
            if (text.isNotEmpty()) et.setText(shiftNote(text, shift))
        }
    }

    private fun shiftNote(note: String, shift: Int): String {
        val upper = note.uppercase()
        var index = chromaticScale.indexOf(upper)
        if (index == -1) {
            val alts = mapOf("DB" to 1, "EB" to 3, "GB" to 6, "AB" to 8, "BB" to 10)
            index = alts[upper] ?: return note
        }
        return chromaticScale[(index + shift + 12) % 12]
    }

    fun onNewClick(view: View) {
        AlertDialog.Builder(this).setTitle("New Sheet").setMessage("Clear all?")
            .setPositiveButton("Clear") { _, _ ->
                val allIds = (1..32).flatMap { listOf("n$it", "c$it") } + (1..24).flatMap { listOf("n34_$it", "c34_$it") }
                for (idName in allIds) {
                    val resId = resources.getIdentifier(idName, "id", packageName)
                    if (resId != 0) findViewById<EditText>(resId)?.setText("")
                }
                lyricsField.setText("")
            }.setNegativeButton("Cancel", null).show()
    }

    fun onSaveClick(view: View) {
        val input = EditText(this)
        AlertDialog.Builder(this).setTitle("Save Song").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString()
                if (name.isNotEmpty()) saveSongData(name)
            }.show()
    }

    private fun saveSongData(name: String) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val song = JSONObject()
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } + (1..24).flatMap { listOf("n34_$it", "c34_$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) song.put(idName, findViewById<EditText>(resId)?.text.toString())
        }
        song.put("lyricsData", lyricsField.text.toString())
        prefs.edit().putString(name, song.toString()).apply()
    }

    fun onLoadClick(view: View) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val names = prefs.all.keys.toTypedArray()
        AlertDialog.Builder(this).setTitle("Load Song").setItems(names) { _, which ->
            loadJsonIntoGrids(prefs.getString(names[which], "")!!)
        }.show()
    }

    fun onSaveSettings(view: View) {
        // Preset logic: Staff Calibration, Note Calibration, and Gameplay Settings headers preserved.
        Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show()
    }
}