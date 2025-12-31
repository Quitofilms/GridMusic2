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

    private val chromaticScale = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        grid44 = findViewById(R.id.grid44)
        grid34 = findViewById(R.id.grid34)
        lyricsField = findViewById(R.id.lyricsField)
        timeSignatureToggle = findViewById(R.id.timeSignatureToggle)

        val editButton: FloatingActionButton = findViewById(R.id.editButton)

        setupFocusListeners()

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
                        view.setBackgroundColor(Color.parseColor("#E3F2FD")) // Light Blue Highlight
                    } else {
                        view.setBackgroundColor(Color.WHITE)
                    }
                }
            }
        }
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                findViewById<EditText>(resId)?.isFocusableInTouchMode = isEditMode
            }
        }
        lyricsField.isFocusableInTouchMode = isEditMode
    }

    fun onSymbolClick(view: View) {
        val button = view as Button
        currentFocusedEditText?.let {
            it.setText(button.text)
        }
    }

    // --- TRANSPOSE LOGIC (NOTES & CHORDS) ---
    fun onTransposeUp(view: View) = transposeAll(1)
    fun onTransposeDown(view: View) = transposeAll(-1)

    private fun transposeAll(semitones: Int) {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            val et = findViewById<EditText>(resId) ?: continue
            val currentText = et.text.toString().trim()
            if (currentText.isNotEmpty()) {
                et.setText(shiftNote(currentText, semitones))
            }
        }
    }

    private fun shiftNote(note: String, shift: Int): String {
        val upperNote = note.uppercase()
        var index = chromaticScale.indexOf(upperNote)
        if (index == -1) {
            val altNotes = mapOf("DB" to 1, "EB" to 3, "GB" to 6, "AB" to 8, "BB" to 10)
            index = altNotes[upperNote] ?: return note
        }
        val newIndex = (index + shift + 12) % 12
        return chromaticScale[newIndex]
    }

    // --- NEW CHART / CLEAR LOGIC ---
    fun onNewClick(view: View) {
        AlertDialog.Builder(this)
            .setTitle("New Sheet")
            .setMessage("Clear all data?")
            .setPositiveButton("Clear") { _, _ ->
                val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                        (1..24).flatMap { listOf("n34_$it", "c34_$it") }
                for (idName in allIds) {
                    val resId = resources.getIdentifier(idName, "id", packageName)
                    if (resId != 0) findViewById<EditText>(resId)?.setText("")
                }
                lyricsField.setText("")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // --- SAVE / LOAD / MANAGEMENT (INCLUDES LYRICS) ---
    fun onSaveClick(view: View) {
        val input = EditText(this)
        input.hint = "Enter Song Name"
        AlertDialog.Builder(this).setTitle("Save Song").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString()
                if (name.isNotEmpty()) saveSongData(name)
            }.setNegativeButton("Cancel", null).show()
    }

    private fun saveSongData(songName: String) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val songObject = JSONObject()
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") } +
                (1..24).flatMap { listOf("n34_$it", "c34_$it") }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) songObject.put(idName, findViewById<EditText>(resId)?.text.toString())
        }
        songObject.put("lyricsData", lyricsField.text.toString())

        prefs.edit().putString(songName, songObject.toString()).apply()
        Toast.makeText(this, "Saved: $songName", Toast.LENGTH_SHORT).show()
    }

    fun onLoadClick(view: View) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val songNames = prefs.all.keys.toTypedArray()
        AlertDialog.Builder(this).setTitle("Song List")
            .setItems(songNames) { _, which -> loadSongData(songNames[which]) }
            .setNeutralButton("Manage Files") { _, _ -> showManagementMenu(songNames) }
            .show()
    }

    private fun loadSongData(songName: String) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val jsonString = prefs.getString(songName, null) ?: return
        val songObject = JSONObject(jsonString)

        for (idName in songObject.keys()) {
            if (idName == "lyricsData") {
                lyricsField.setText(songObject.getString(idName))
            } else {
                val resId = resources.getIdentifier(idName, "id", packageName)
                if (resId != 0) findViewById<EditText>(resId)?.setText(songObject.getString(idName))
            }
        }
        Toast.makeText(this, "Loaded: $songName", Toast.LENGTH_SHORT).show()
    }

    private fun showManagementMenu(songNames: Array<String>) {
        AlertDialog.Builder(this).setTitle("Manage Files")
            .setItems(songNames) { _, which ->
                val selected = songNames[which]
                val options = arrayOf("Share", "Delete", "Duplicate", "Rename")
                AlertDialog.Builder(this).setTitle("Manage: $selected")
                    .setItems(options) { _, idx ->
                        when (idx) {
                            0 -> shareSong(selected)
                            1 -> deleteSong(selected)
                            2 -> duplicateSong(selected)
                            3 -> renameSong(selected)
                        }
                    }.show()
            }.show()
    }

    private fun shareSong(name: String) {
        val data = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE).getString(name, "")
        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Song: $name\nData: $data")
            type = "text/plain"
        }
        startActivity(Intent.createChooser(intent, "Share via"))
    }

    private fun deleteSong(name: String) {
        AlertDialog.Builder(this).setTitle("Confirm Delete").setMessage("Delete $name?")
            .setPositiveButton("Yes") { _, _ ->
                getSharedPreferences("SavedSongs", Context.MODE_PRIVATE).edit().remove(name).apply()
                Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("No", null).show()
    }

    private fun duplicateSong(name: String) {
        val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        prefs.edit().putString("${name}_Copy", prefs.getString(name, null)).apply()
        Toast.makeText(this, "Duplicated", Toast.LENGTH_SHORT).show()
    }

    private fun renameSong(name: String) {
        val input = EditText(this).apply { setText(name) }
        AlertDialog.Builder(this).setTitle("Rename").setView(input)
            .setPositiveButton("OK") { _, _ ->
                val prefs = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
                val data = prefs.getString(name, null)
                prefs.edit().remove(name).putString(input.text.toString(), data).apply()
                Toast.makeText(this, "Renamed", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Cancel", null).show()
    }

    fun onSaveSettings(view: View) {
        // Preserving logic for sliders
        Toast.makeText(this, "Calibration Saved", Toast.LENGTH_SHORT).show()
    }
}