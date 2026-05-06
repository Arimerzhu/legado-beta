package io.legado.app.ui.bookStore.source

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.databinding.DialogStoreSourceEditBinding
import io.legado.app.lib.theme.primaryColor
import io.legado.app.utils.setLayout
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StoreSourceEditDialog() : BaseDialogFragment(R.layout.dialog_store_source_edit, true) {

    constructor(source: BookStoreSource) : this() {
        arguments = Bundle().apply {
            putString("sourceUrl", source.sourceUrl)
            putString("sourceName", source.sourceName)
            putInt("sourceType", source.sourceType)
            putString("opdsUrl", source.opdsUrl)
            putString("searchUrl", source.searchUrl)
            putString("browseUrl", source.browseUrl)
            putString("detailUrl", source.detailUrl)
            putString("sourceComment", source.sourceComment)
        }
    }

    private val binding by viewBinding(DialogStoreSourceEditBinding::bind)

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

        val sourceUrl = arguments.getString("sourceUrl") ?: let {
            dismiss()
            return
        }
        val sourceName = arguments.getString("sourceName") ?: ""
        val sourceType = arguments.getInt("sourceType", BookStoreSource.TYPE_OPDS)
        val opdsUrl = arguments.getString("opdsUrl") ?: ""
        val searchUrl = arguments.getString("searchUrl") ?: ""
        val browseUrl = arguments.getString("browseUrl") ?: ""
        val detailUrl = arguments.getString("detailUrl") ?: ""
        val sourceComment = arguments.getString("sourceComment") ?: ""

        binding.run {
            editName.setText(sourceName)
            editUrl.setText(sourceUrl)
            editOpdsUrl.setText(opdsUrl)
            editSearchUrl.setText(searchUrl)
            editBrowseUrl.setText(browseUrl)
            editComment.setText(sourceComment)

            if (sourceType == BookStoreSource.TYPE_OPDS) {
                rgType.check(R.id.rb_opds)
            } else {
                rgType.check(R.id.rb_api)
            }

            tvCancel.setOnClickListener {
                dismiss()
            }
            tvOk.setOnClickListener {
                val updatedSource = BookStoreSource(
                    sourceUrl = editUrl.text?.toString()?.trim() ?: sourceUrl,
                    sourceName = editName.text?.toString()?.trim() ?: "",
                    sourceType = if (rgType.checkedRadioButtonId == R.id.rb_opds)
                        BookStoreSource.TYPE_OPDS else BookStoreSource.TYPE_WEB_API,
                    opdsUrl = editOpdsUrl.text?.toString()?.trim()?.ifBlank { null },
                    searchUrl = editSearchUrl.text?.toString()?.trim()?.ifBlank { null },
                    browseUrl = editBrowseUrl.text?.toString()?.trim()?.ifBlank { null },
                    detailUrl = detailUrl.ifBlank { null },
                    sourceComment = editComment.text?.toString()?.trim()?.ifBlank { null },
                    enabled = true
                )
                lifecycleScope.launch {
                    withContext(IO) {
                        if (appDb.bookStoreSourceDao.has(updatedSource.sourceUrl)) {
                            appDb.bookStoreSourceDao.update(updatedSource)
                        } else {
                            appDb.bookStoreSourceDao.insert(updatedSource)
                        }
                    }
                    dismiss()
                }
            }
        }
    }
}
