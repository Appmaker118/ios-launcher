package com.ioslauncher

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView

class MaterialSearchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private var onQueryTextListener: OnQueryTextListener? = null
    private var editText: EditText? = null

    init {
        inflate(context, R.layout.material_search_view, this)

        editText = findViewById(R.id.searchEditText)
        if (editText != null) {
            editText.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
                    onQueryTextListener?.onQueryTextSubmit(editText?.text?.toString())
                    true
                } else false
            }

            editText.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {}
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(c: CharSequence?, start: Int, before: Int, count: Int) {
                    onQueryTextListener?.onQueryTextChange(c?.toString() ?: "")
                }
            })
        }

        findViewById<ImageView>(R.id.closeBtn).setOnClickListener {
            editText?.setText("")
            editText?.setVisibility(View.GONE)
            findViewById<ImageView>(R.id.clearBtn).setVisibility(View.GONE)
        }
    }

    interface OnQueryTextListener {
        fun onQueryTextSubmit(query: String?): Boolean
        fun onQueryTextChange(newText: String?)
    }

    fun setOnQueryTextListener(listener: OnQueryTextListener?) {
        this.onQueryTextListener = listener
    }

    fun startSearch() {
        if (editText != null) {
            editText.isEnabled = true
            editText.isFocusable = true
            editText.isFocusableInTouchMode = true
            editText.requestFocus()
            val inputMethodManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.showSoftInput(editText, InputMethodManager.SHOW_FORCED)
        }
    }

    fun stopSearch() {
        if (editText != null) {
            editText.isEnabled = false
            editText.isFocusable = false
            editText.isFocusableInTouchMode = false
            val inputMethodManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.hideSoftInputFromWindow(editText.windowToken, 0)
        }
    }
}