package io.legado.app.ui.book.read

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookAnnotation
import io.legado.app.databinding.DialogAnnotationBinding
import io.legado.app.lib.theme.primaryColor
import io.legado.app.utils.setLayout
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnnotationDialog() : BaseDialogFragment(R.layout.dialog_annotation, true) {

    constructor(
        bookUrl: String,
        chapterIndex: Int,
        startPos: Int,
        endPos: Int,
        selectedText: String,
        existingAnnotation: String = "",
        existingType: Int = BookAnnotation.TYPE_USER,
        editPos: Int = -1
    ) : this() {
        arguments = Bundle().apply {
            putString("bookUrl", bookUrl)
            putInt("chapterIndex", chapterIndex)
            putInt("startPos", startPos)
            putInt("endPos", endPos)
            putString("selectedText", selectedText)
            putString("existingAnnotation", existingAnnotation)
            putInt("existingType", existingType)
            putInt("editPos", editPos)
        }
    }

    private val binding by viewBinding(DialogAnnotationBinding::bind)

    override fun onStart() {
        super.onStart()
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.toolBar.setBackgroundColor(primaryColor)
        val arguments = arguments ?: let {
            dismiss()
            return
        }

        val bookUrl = arguments.getString("bookUrl") ?: let {
            dismiss()
            return
        }
        val chapterIndex = arguments.getInt("chapterIndex")
        val startPos = arguments.getInt("startPos")
        val endPos = arguments.getInt("endPos")
        val selectedText = arguments.getString("selectedText") ?: ""
        val existingAnnotation = arguments.getString("existingAnnotation") ?: ""
        val existingType = arguments.getInt("existingType", BookAnnotation.TYPE_USER)
        val editPos = arguments.getInt("editPos", -1)

        binding.tvFooterLeft.visible(editPos >= 0)
        binding.run {
            tvSelectedText.text = selectedText
            editAnnotation.setText(existingAnnotation)

            val typeToCheckId = when (existingType) {
                BookAnnotation.TYPE_ALLUSION -> R.id.rb_allusion
                BookAnnotation.TYPE_CHARACTER -> R.id.rb_character
                BookAnnotation.TYPE_BACKGROUND -> R.id.rb_background
                else -> R.id.rb_user
            }
            rgType.check(typeToCheckId)

            tvCancel.setOnClickListener {
                dismiss()
            }
            tvOk.setOnClickListener {
                val annotation = BookAnnotation(
                    bookUrl = bookUrl,
                    chapterIndex = chapterIndex,
                    startPos = startPos,
                    endPos = endPos,
                    selectedText = selectedText,
                    annotation = editAnnotation.text?.toString() ?: "",
                    type = getSelectedType(),
                    isUserAdded = true
                )
                lifecycleScope.launch {
                    withContext(IO) {
                        appDb.bookAnnotationDao.insert(annotation)
                    }
                    dismiss()
                }
            }
            tvFooterLeft.setOnClickListener {
                val annotation = BookAnnotation(
                    bookUrl = bookUrl,
                    chapterIndex = chapterIndex,
                    startPos = startPos,
                    endPos = endPos
                )
                lifecycleScope.launch {
                    withContext(IO) {
                        appDb.bookAnnotationDao.delete(annotation)
                    }
                    dismiss()
                }
            }
        }
    }

    private fun getSelectedType(): Int {
        return when (binding.rgType.checkedRadioButtonId) {
            R.id.rb_allusion -> BookAnnotation.TYPE_ALLUSION
            R.id.rb_character -> BookAnnotation.TYPE_CHARACTER
            R.id.rb_background -> BookAnnotation.TYPE_BACKGROUND
            else -> BookAnnotation.TYPE_USER
        }
    }
}
