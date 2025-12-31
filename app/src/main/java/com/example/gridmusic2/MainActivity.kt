/* * MainActivity.kt - Version 1.1.5
 * Sync: ToggleSystem_v2 | GridEdit_v15 | ConstantsVault_v2
 */
package com.example.gridmusic2

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TableLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toggle = findViewById<RadioGroup>(R.id.timeSignatureToggle)
        val grid34 = findViewById<TableLayout>(R.id.grid34)
        val grid44 = findViewById<TableLayout>(R.id.grid44)
        val editButton = findViewById<FloatingActionButton>(R.id.editButton)
        val symbolKeyboard = findViewById<LinearLayout>(R.id.symbolKeyboard)

        toggle.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radio34) {
                grid34.visibility = View.VISIBLE
                grid44.visibility = View.GONE
            } else {
                grid34.visibility = View.GONE
                grid44.visibility = View.VISIBLE
            }
        }

        editButton.setOnClickListener {
            isEditing = !isEditing
            toggleEditState(grid34, isEditing)
            toggleEditState(grid44, isEditing)
            symbolKeyboard.visibility = if (isEditing) View.VISIBLE else View.GONE
            editButton.setImageResource(if (isEditing) android.R.drawable.ic_menu_save else android.R.drawable.ic_menu_edit)
        }

        toggleEditState(grid34, false)
        toggleEditState(grid44, false)
    }

    fun onSymbolClick(view: View) {
        if (view is Button) {
            val symbol = view.text.toString()
            if (symbol.isNotEmpty()) {
                val focusedView = currentFocus
                if (focusedView is EditText) {
                    val start = Math.max(focusedView.selectionStart, 0)
                    val end = Math.max(focusedView.selectionEnd, 0)
                    focusedView.text.replace(Math.min(start, end), Math.max(start, end), symbol)
                }
            }
        }
    }

    private fun toggleEditState(view: View, enabled: Boolean) {
        if (view is EditText) {
            view.isEnabled = enabled
            view.isFocusable = enabled
            view.isFocusableInTouchMode = enabled
            if (!enabled) view.clearFocus()
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                toggleEditState(view.getChildAt(i), enabled)
            }
        }
    }
}