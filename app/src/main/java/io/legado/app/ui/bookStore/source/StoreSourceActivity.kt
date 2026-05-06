package io.legado.app.ui.bookStore.source

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import io.legado.app.R
import io.legado.app.base.VMBaseActivity
import io.legado.app.data.AppDatabase
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.databinding.ActivityStoreSourceBinding
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.theme.primaryColor
import io.legado.app.utils.flowWithLifecycleAndDatabaseChange
import io.legado.app.utils.setEdgeEffectColor
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * 书城来源管理
 */
class StoreSourceActivity :
    VMBaseActivity<ActivityStoreSourceBinding, StoreSourceViewModel>(),
    StoreSourceAdapter.CallBack {

    override val binding by viewBinding(ActivityStoreSourceBinding::inflate)
    override val viewModel by viewModels<StoreSourceViewModel>()
    private val adapter by lazy { StoreSourceAdapter(this, this) }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        initToolbar()
        initRecyclerView()
        initDataObserver()
    }

    override fun onCompatCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_store_source, menu)
        return true
    }

    override fun onCompatOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.menu_add_source -> addSourceDialog()
        }
        return super.onCompatOptionsItemSelected(item)
    }

    private fun initToolbar() {
        setSupportActionBar(binding.titleBar.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.book_store_source_manage)
    }

    private fun initRecyclerView() {
        binding.recyclerView.setEdgeEffectColor(primaryColor)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun initDataObserver() {
        lifecycleScope.launch {
            appDb.bookStoreSourceDao.flowAll()
                .flowWithLifecycleAndDatabaseChange(
                    lifecycle,
                    Lifecycle.State.RESUMED,
                    AppDatabase.BOOK_STORE_SOURCE_TABLE_NAME
                )
                .catch { }
                .conflate()
                .flowOn(IO)
                .collect {
                    adapter.setItems(it)
                }
        }
    }

    private fun addSourceDialog() {
        alert(R.string.add_book_store_source) {
            val input = android.widget.EditText(this@StoreSourceActivity).apply {
                hint = getString(R.string.source_url_hint)
            }
            customView { input }
            okButton {
                val url = input.text.toString().trim()
                if (url.isNotEmpty()) {
                    addSourceByUrl(url)
                }
            }
            cancelButton()
        }
    }

    private fun addSourceByUrl(url: String) {
        // 根据 URL 自动判断类型
        val source = BookStoreSource(
            sourceUrl = url,
            sourceName = url.substringAfter("://").substringBefore("/").substringBefore("?"),
            sourceType = if (url.contains("opds", true)) BookStoreSource.TYPE_OPDS else BookStoreSource.TYPE_WEB_API,
            opdsUrl = if (url.contains("opds", true)) url else null,
            searchUrl = if (!url.contains("opds", true)) "$url?q={keyword}" else null
        )
        viewModel.saveSource(source)
        toastOnUi(R.string.source_added)
    }

    override fun onEnable(source: BookStoreSource) {
        viewModel.toggleSource(source)
    }

    override fun onDelete(source: BookStoreSource) {
        alert(R.string.draw) {
            setMessage(getString(R.string.sure_del) + "\n" + source.sourceName)
            noButton()
            yesButton {
                viewModel.deleteSource(source)
            }
        }
    }

    override fun onEdit(source: BookStoreSource) {
        showDialogFragment(StoreSourceEditDialog(source))
    }
}
