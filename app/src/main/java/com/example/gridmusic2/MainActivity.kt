package com.example.gridmusic2

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

class MainActivity : AppCompatActivity() {

    private var isEditMode: Boolean = true
    private var isNotesVisible: Boolean = false
    private var currentFocusedEditText: EditText? = null
    private var currentSongName: String = "AutoSaved"

    private lateinit var grid44: TableLayout
    private lateinit var lyricsField: EditText
    private lateinit var lyricsViewer: TextView
    private lateinit var lyricsViewerContainer: View
    private lateinit var notesContainer: View
    private lateinit var symbolToolbar: LinearLayout
    private lateinit var txtTimeSigDisplay: TextView
    private lateinit var songTitleField: EditText
    private lateinit var btnNotes: Button

    private val noteToIdx = mapOf(
        "C" to 0, "C#" to 1, "DB" to 1, "D" to 2, "D#" to 3, "EB" to 3,
        "E" to 4, "F" to 5, "F#" to 6, "GB" to 6, "G" to 7, "G#" to 8,
        "AB" to 8, "A" to 9, "A#" to 10, "BB" to 10, "B" to 11
    )
    private val chromaticScale = arrayOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hideSystemUI()

        grid44 = findViewById(R.id.grid44)
        lyricsField = findViewById(R.id.lyricsField)
        lyricsViewer = findViewById(R.id.lyricsViewer)
        lyricsViewerContainer = findViewById(R.id.lyricsViewerContainer)
        notesContainer = findViewById(R.id.notesContainer)
        symbolToolbar = findViewById(R.id.symbolToolbar)
        txtTimeSigDisplay = findViewById(R.id.txtTimeSigDisplay)
        songTitleField = findViewById(R.id.songTitle)
        btnNotes = findViewById(R.id.btnNotes)

        findViewById<Button>(R.id.btnBottomEdit)?.setOnClickListener { toggleEditMode() }
        findViewById<Button>(R.id.btn_prev).setOnClickListener { moveFocus(forward = false) }
        findViewById<Button>(R.id.btn_next).setOnClickListener { moveFocus(forward = true) }

        setupFocusListeners()

        isEditMode = true
        toggleEditMode()
    }

    private fun hideSystemUI() {
        val controller = window.decorView.windowInsetsController
        if (controller != null) {
            controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun syncLyricsViewer() {
        lyricsViewer.text = lyricsField.text.toString()
    }

    fun toggleNotesMode(view: View) {
        isNotesVisible = !isNotesVisible
        if (isNotesVisible) {
            grid44.visibility = View.GONE
            lyricsViewerContainer.visibility = View.GONE
            notesContainer.visibility = View.VISIBLE
            btnNotes.text = "SAVE"
            btnNotes.setBackgroundColor(Color.GREEN)
            lyricsField.requestFocus()
        } else {
            notesContainer.visibility = View.GONE
            lyricsViewerContainer.visibility = if (isEditMode) View.GONE else View.VISIBLE
            grid44.visibility = View.VISIBLE
            btnNotes.text = "NOTES"
            btnNotes.setBackgroundColor(Color.WHITE)
            syncLyricsViewer()
            saveSongData(songTitleField.text.toString().trim().ifEmpty { currentSongName })
        }
    }

    fun toggleEditMode(view: View? = null) {
        isEditMode = !isEditMode
        if (isNotesVisible && isEditMode) toggleNotesMode(btnNotes)

        if (isEditMode) {
            findViewById<Button>(R.id.btnBottomEdit)?.text = "SAVE"
            symbolToolbar.visibility = View.VISIBLE
            lyricsViewerContainer.visibility = View.GONE
        } else {
            val editedName = songTitleField.text.toString().trim()
            if (editedName.isNotEmpty()) currentSongName = editedName
            saveSongData(currentSongName)
            findViewById<Button>(R.id.btnBottomEdit)?.text = "EDIT"
            symbolToolbar.visibility = View.GONE
            lyricsViewerContainer.visibility = View.VISIBLE
            syncLyricsViewer()
            currentFocusedEditText?.clearFocus()
        }

        val allIds = (1..32).flatMap { listOf("n$it", "c$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) findViewById<EditText>(resId)?.isFocusableInTouchMode = isEditMode
        }
        songTitleField.isFocusableInTouchMode = isEditMode
    }

    fun onShiftRightClick(view: View) {
        val currentView = currentFocusedEditText ?: return
        val currentIdName = resources.getResourceEntryName(currentView.id)
        val currentIndex = currentIdName.replace("[^0-9]".toRegex(), "").toInt()

        for (i in 32 downTo currentIndex + 1) {
            val fromC = findViewById<EditText>(resources.getIdentifier("c${i - 1}", "id", packageName))
            val toC = findViewById<EditText>(resources.getIdentifier("c$i", "id", packageName))
            val fromN = findViewById<EditText>(resources.getIdentifier("n${i - 1}", "id", packageName))
            val toN = findViewById<EditText>(resources.getIdentifier("n$i", "id", packageName))
            toC?.setText(fromC?.text.toString())
            toN?.setText(fromN?.text.toString())
        }
        findViewById<EditText>(resources.getIdentifier("c$currentIndex", "id", packageName))?.setText("")
        findViewById<EditText>(resources.getIdentifier("n$currentIndex", "id", packageName))?.setText("")
    }

    fun onShiftLeftClick(view: View) {
        val currentView = currentFocusedEditText ?: return
        val currentIdName = resources.getResourceEntryName(currentView.id)
        val currentIndex = currentIdName.replace("[^0-9]".toRegex(), "").toInt()

        for (i in currentIndex until 32) {
            val fromC = findViewById<EditText>(resources.getIdentifier("c${i + 1}", "id", packageName))
            val toC = findViewById<EditText>(resources.getIdentifier("c$i", "id", packageName))
            val fromN = findViewById<EditText>(resources.getIdentifier("n${i + 1}", "id", packageName))
            val toN = findViewById<EditText>(resources.getIdentifier("n$i", "id", packageName))
            toC?.setText(fromC?.text.toString())
            toN?.setText(fromN?.text.toString())
        }
        findViewById<EditText>(resources.getIdentifier("c32", "id", packageName))?.setText("")
        findViewById<EditText>(resources.getIdentifier("n32", "id", packageName))?.setText("")
    }

    fun onNewSongWorkflow(view: View) {
        val input = EditText(this)
        input.hint = "Enter Song Title"
        AlertDialog.Builder(this).setTitle("New Song").setView(input)
            .setPositiveButton("Create") { _, _ ->
                val newTitle = input.text.toString().trim()
                if (newTitle.isNotEmpty()) {
                    clearAllGridData()
                    currentSongName = newTitle
                    songTitleField.setText(newTitle)
                    if (!isEditMode) toggleEditMode()
                    saveSongData(newTitle)
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun clearAllGridData() {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) findViewById<EditText>(resId)?.setText("")
        }
        lyricsField.setText("")
        lyricsViewer.text = ""
    }

    fun onResetClick(view: View) {
        AlertDialog.Builder(this).setTitle("Reset Grid").setMessage("Clear current data?")
            .setPositiveButton("Clear") { _, _ -> clearAllGridData() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun transposeAll(shift: Int) {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            val et = findViewById<EditText>(resId) ?: continue
            val text = et.text.toString().trim()
            if (text.isNotEmpty() && idName.startsWith("c")) {
                if (text.contains("/")) {
                    et.setText(text.split("/").joinToString("/") { processChordLogic(it, shift) })
                } else {
                    et.setText(processChordLogic(text, shift))
                }
            }
        }
    }

    private fun processChordLogic(chordText: String, shift: Int): String {
        if (chordText.isEmpty()) return ""
        val rootLen = if (chordText.length >= 2 && (chordText[1] == '#' || chordText[1].lowercaseChar() == 'b')) 2 else 1
        val root = chordText.substring(0, rootLen).uppercase()
        val suffix = chordText.substring(rootLen)
        val startIdx = noteToIdx[root] ?: return chordText
        var newIdx = (startIdx + shift) % 12
        if (newIdx < 0) newIdx += 12
        return chromaticScale[newIdx] + suffix
    }

    fun onTransposeUp(view: View) = transposeAll(1)
    fun onTransposeDown(view: View) = transposeAll(-1)

    private fun getAppFolder(): File {
        val folder = File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "GridMusic")
        if (!folder.exists()) folder.mkdirs()
        return folder
    }

    private fun saveSongData(name: String) {
        val song = JSONObject()
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) song.put(idName, findViewById<EditText>(resId)?.text.toString())
        }
        song.put("lyricsData", lyricsField.text.toString())
        val file = File(getAppFolder(), "${name.ifEmpty { "Untitled" }}.json")
        try {
            FileOutputStream(file).use { it.write(song.toString().toByteArray()) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun onLoadClick(view: View) {
        if (isNotesVisible) toggleNotesMode(btnNotes)
        if (isEditMode) toggleEditMode()

        val folder = getAppFolder()
        val files = folder.listFiles { _, name -> name.endsWith(".json") }?.sortedBy { it.name } ?: emptyList()
        val names = files.map { it.name.removeSuffix(".json") }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val dialog = AlertDialog.Builder(this).setTitle("Manage Songs").setView(container).setNegativeButton("Close", null).create()

        for (songName in names) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 12, 0, 12)
            }

            val tv = TextView(this).apply {
                text = songName
                textSize = 18f
                setTextColor(Color.BLACK)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    currentSongName = songName
                    songTitleField.setText(songName)
                    val file = File(folder, "$songName.json")
                    if (file.exists()) loadJsonIntoGrids(file.readText())
                    dialog.dismiss()
                }
            }

            // Rename Button
            val btnRen = Button(this).apply {
                text = "R"
                layoutParams = LinearLayout.LayoutParams(110, 120)
                setOnClickListener {
                    val input = EditText(this@MainActivity).apply { setText(songName) }
                    AlertDialog.Builder(this@MainActivity).setTitle("Rename").setView(input)
                        .setPositiveButton("OK") { _, _ ->
                            val newName = input.text.toString().trim()
                            if (newName.isNotEmpty() && newName != songName) {
                                val oldF = File(folder, "$songName.json")
                                val newF = File(folder, "$newName.json")
                                if (oldF.renameTo(newF)) {
                                    if (currentSongName == songName) {
                                        currentSongName = newName
                                        songTitleField.setText(newName)
                                    }
                                    dialog.dismiss()
                                    onLoadClick(btnNotes)
                                }
                            }
                        }.setNegativeButton("Cancel", null).show()
                }
            }

            // Duplicate Button
            val btnDup = Button(this).apply {
                text = "D"
                layoutParams = LinearLayout.LayoutParams(110, 120)
                setOnClickListener {
                    val oldF = File(folder, "$songName.json")
                    val newF = File(folder, "$songName (Copy).json")
                    if (oldF.exists()) {
                        oldF.copyTo(newF, overwrite = true)
                        dialog.dismiss()
                        onLoadClick(btnNotes)
                    }
                }
            }

            // Share Button
            val btnShare = Button(this).apply {
                text = "S"
                layoutParams = LinearLayout.LayoutParams(110, 120)
                setOnClickListener {
                    try {
                        val file = File(folder, "$songName.json")
                        val uri = FileProvider.getUriForFile(this@MainActivity, "com.example.gridmusic2.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(intent, "Share Song"))
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Share error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Delete Button
            val btnDel = Button(this).apply {
                text = "X"
                layoutParams = LinearLayout.LayoutParams(110, 120)
                setOnClickListener {
                    File(folder, "$songName.json").delete()
                    container.removeView(row)
                }
            }

            row.addView(tv)
            row.addView(btnRen)
            row.addView(btnDup)
            row.addView(btnShare)
            row.addView(btnDel)
            container.addView(row)
        }
        dialog.show()
    }

    private fun loadJsonIntoGrids(json: String) {
        val song = JSONObject(json)
        for (idName in song.keys()) {
            if (idName == "lyricsData") {
                lyricsField.setText(song.getString(idName))
                syncLyricsViewer()
            } else {
                val resId = resources.getIdentifier(idName, "id", packageName)
                if (resId != 0) findViewById<EditText>(resId)?.setText(song.getString(idName))
            }
        }
    }

    private fun setupFocusListeners() {
        val allIds = (1..32).flatMap { listOf("n$it", "c$it") }
        for (idName in allIds) {
            val resId = resources.getIdentifier(idName, "id", packageName)
            if (resId != 0) {
                findViewById<EditText>(resId)?.setOnFocusChangeListener { v, h ->
                    val view = v as EditText
                    if (h) {
                        currentFocusedEditText = view
                        view.setBackgroundColor(Color.parseColor("#E3F2FD"))
                    } else {
                        view.setBackgroundColor(Color.WHITE)
                    }
                }
            }
        }
    }

    fun onSymbolClick(view: View) {
        if (!isEditMode) return
        val sym = (view as Button).text.toString()
        currentFocusedEditText?.let { it.text.replace(it.selectionStart, it.selectionEnd, sym) }
    }

    fun onImportFileClick(view: View) {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "*/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(Intent.createChooser(intent, "Select Song File"), 1001)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                try {
                    val inputStream = contentResolver.openInputStream(uri)
                    val reader = BufferedReader(InputStreamReader(inputStream))
                    val stringBuilder = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) { stringBuilder.append(line) }

                    val jsonData = stringBuilder.toString()
                    loadJsonIntoGrids(jsonData)

                    val importedTitle = "Imported_" + System.currentTimeMillis()
                    currentSongName = importedTitle
                    songTitleField.setText(importedTitle)
                    saveSongData(importedTitle)

                    Toast.makeText(this, "Song Imported & Saved", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Import Failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun moveFocus(forward: Boolean) {
        val dir = if (forward) View.FOCUS_RIGHT else View.FOCUS_LEFT
        val next = (currentFocus as? EditText)?.focusSearch(dir)
        if (next is EditText) {
            next.requestFocus()
            next.setSelection(next.text.length)
        }
    }
}