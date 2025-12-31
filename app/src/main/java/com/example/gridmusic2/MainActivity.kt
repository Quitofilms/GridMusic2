package com.example.gridmusic2

import android.content.Context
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
    private lateinit var symbolKeyboard: LinearLayout
    private lateinit var timeSignatureToggle: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        grid44 = findViewById(R.id.grid44)
        grid34 = findViewById(R.id.grid34)
        symbolKeyboard = findViewById(R.id.symbolKeyboard)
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
        val allIds = (1..32).map { "n$it" } + (1..32).map { "c$it" } +
                (1..24).map { "n34_$it" } + (1..24).map { "c34_$it" }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                val et = findViewById<EditText>(resId)
                et?.setOnFocusChangeListener { v, hasFocus ->
                    if (hasFocus) currentFocusedEditText = v as EditText
                }
            }
        }
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode
        symbolKeyboard.visibility = if (isEditMode) View.VISIBLE else View.GONE
        val allIds = (1..32).map { "n$it" } + (1..32).map { "c$it" } +
                (1..24).map { "n34_$it" } + (1..24).map { "c34_$it" }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            findViewById<EditText>(resId)?.isFocusableInTouchMode = isEditMode
        }
    }

    fun onSymbolClick(view: View) {
        val button = view as Button
        currentFocusedEditText?.let {
            it.setText(button.text)
            // Auto-advance focus is handled by XML imeOptions and nextFocus properties
        }
    }

    // --- SAVE LOGIC ---
    fun onSaveClick(view: View) {
        val input = EditText(this)
        input.hint = "Enter Song Name"

        AlertDialog.Builder(this)
            .setTitle("Save Song")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString()
                if (name.isNotEmpty()) saveSongData(name)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveSongData(songName: String) {
        val sharedPreferences = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val songObject = JSONObject()

        val allIds = (1..32).map { "n$it" } + (1..32).map { "c$it" } +
                (1..24).map { "n34_$it" } + (1..24).map { "c34_$it" }

        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            val text = findViewById<EditText>(resId)?.text.toString()
            songObject.put(idName, text)
        }

        sharedPreferences.edit().putString(songName, songObject.toString()).apply()
        Toast.makeText(this, "Saved: $songName", Toast.LENGTH_SHORT).show()
    }

    // --- LIST / LOAD LOGIC ---
    fun onLoadClick(view: View) {
        val sharedPreferences = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val songNames = sharedPreferences.all.keys.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Load Song")
            .setItems(songNames) { _, which ->
                loadSongData(songNames[which])
            }
            .show()
    }

    private fun loadSongData(songName: String) {
        val sharedPreferences = getSharedPreferences("SavedSongs", Context.MODE_PRIVATE)
        val jsonString = sharedPreferences.getString(songName, null) ?: return
        val songObject = JSONObject(jsonString)

        for (idName in songObject.keys()) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                findViewById<EditText>(resId)?.setText(songObject.getString(idName))
            }
        }
        Toast.makeText(this, "Loaded: $songName", Toast.LENGTH_SHORT).show()
    }

    // --- CustomEditor Stub ---
    fun onSaveSettings(view: View) {
        // Logic for Staff/Note/Gameplay sliders preservation
        Toast.makeText(this, "Calibration Settings Saved", Toast.LENGTH_SHORT).show()
    }
}