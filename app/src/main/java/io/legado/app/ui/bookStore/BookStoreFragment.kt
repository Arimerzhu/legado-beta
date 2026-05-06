package io.legado.app.ui.bookStore

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import io.legado.app.R
import io.legado.app.base.VMBaseFragment
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.databinding.FragmentBookStoreBinding
import io.legado.app.lib.theme.primaryColor
import io.legado.app.lib.theme.primaryTextColor
import io.legado.app.model.bookStore.StoreBook
import io.legado.app.ui.bookStore.detail.StoreBookDetailActivity
import io.legado.app.ui.bookStore.source.StoreSourceActivity
import io.legado.app.ui.main.MainFragmentInterface
import io.legado.app.utils.applyTint
import io.legado.app.utils.setEdgeEffectColor
import io.legado.app.utils.startActivity
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding

/**
 * 书城界面
 */
class BookStoreFragment() : VMBaseFragment<BookStoreViewModel>(R.layout.fragment_book_store),
    MainFragmentInterface,
    StoreBookAdapter.CallBack {

    constructor(position: Int) : this() {
        val bundle = Bundle()
        bundle.putInt("position", position)
        arguments = bundle
    }

    override val position: Int? get() = arguments?.getInt("position")

    override val viewModel by viewModels<BookStoreViewModel>()
    private val binding by viewBinding(FragmentBookStoreBinding::bind)
    private val bookAdapter by lazy { StoreBookAdapter(requireContext(), this) }
    private val searchView: SearchView by lazy {
        binding.titleBar.findViewById(R.id.search_view)
    }
    private var currentSource: BookStoreSource? = null
    private var sources: List<BookStoreSource> = emptyList()

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        setSupportToolbar(binding.titleBar.toolbar)
        initSearchView()
        initRecyclerView()
        initTabLayout()
        loadSources()
    }

    override fun onCompatCreateOptionsMenu(menu: Menu) {
        menuInflater.inflate(R.menu.main_book_store, menu)
    }

    override fun onCompatOptionsItemSelected(item: MenuItem) {
        super.onCompatOptionsItemSelected(item)
        when (item.itemId) {
            R.id.menu_store_source -> startActivity<StoreSourceActivity>()
            R.id.menu_store_search_all -> {
                val query = searchView.query?.toString()
                if (!query.isNullOrBlank()) {
                    searchAll(query)
                }
            }
            R.id.menu_store_market -> showSourceMarketDialog()
        }
    }

    private fun showSourceMarketDialog() {
        context?.let { ctx ->
            io.legado.app.lib.dialogs.alert {
                title = ctx.getString(R.string.source_market)
                message = ctx.getString(R.string.import_community_sources)
                yesButton {
                    // 从预配置的社区仓库导入书源
                    viewModel.importCommunitySources { success ->
                        ctx.toastOnUi(if (success) R.string.import_success else R.string.import_failed)
                        if (success) loadSources()
                    }
                }
                noButton()
            }
        }
    }

    private fun initSearchView() {
        searchView.applyTint(primaryTextColor)
        searchView.isSubmitButtonEnabled = true
        searchView.queryHint = getString(R.string.book_store_search_hint)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                if (!query.isNullOrBlank()) {
                    search(query)
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                return false
            }
        })
    }

    private fun initRecyclerView() {
        binding.recyclerView.setEdgeEffectColor(primaryColor)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = bookAdapter
    }

    private fun initTabLayout() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val source = tab.tag as? BookStoreSource ?: return
                currentSource = source
                browse(source)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {
                val source = tab.tag as? BookStoreSource ?: return
                browse(source)
            }
        })
    }

    private fun loadSources() {
        sources = viewModel.getEnabledSources()
        binding.tabLayout.removeAllTabs()
        sources.forEach { source ->
            val tab = binding.tabLayout.newTab().apply {
                text = source.sourceName
                tag = source
            }
            binding.tabLayout.addTab(tab)
        }
        if (sources.isNotEmpty()) {
            currentSource = sources[0]
            browse(sources[0])
        } else {
            binding.tvEmptyMsg.isVisible = true
            binding.tvEmptyMsg.text = getString(R.string.book_store_empty)
        }
    }

    private fun browse(source: BookStoreSource) {
        binding.progressBar.isVisible = true
        binding.tvEmptyMsg.isGone = true
        viewModel.browse(source,
            onSuccess = { books ->
                binding.progressBar.isGone = true
                updateBookList(books)
            },
            onError = { error ->
                binding.progressBar.isGone = true
                binding.tvEmptyMsg.isVisible = true
                binding.tvEmptyMsg.text = error.localizedMessage ?: getString(R.string.error_get_book_list)
            }
        )
    }

    private fun search(keyword: String) {
        val source = currentSource ?: return
        binding.progressBar.isVisible = true
        binding.tvEmptyMsg.isGone = true
        viewModel.search(source, keyword,
            onSuccess = { books ->
                binding.progressBar.isGone = true
                updateBookList(books)
            },
            onError = { error ->
                binding.progressBar.isGone = true
                binding.tvEmptyMsg.isVisible = true
                binding.tvEmptyMsg.text = error.localizedMessage ?: getString(R.string.error_search)
            }
        )
    }

    private fun searchAll(keyword: String) {
        binding.progressBar.isVisible = true
        binding.tvEmptyMsg.isGone = true
        viewModel.searchAll(keyword,
            onSuccess = { books ->
                binding.progressBar.isGone = true
                updateBookList(books)
            },
            onError = { error ->
                binding.progressBar.isGone = true
                context?.toastOnUi(error.localizedMessage ?: getString(R.string.error_search))
            }
        )
    }

    private fun updateBookList(books: List<StoreBook>) {
        bookAdapter.submitList(books)
        binding.tvEmptyMsg.isGone = books.isNotEmpty()
        if (books.isEmpty()) {
            binding.tvEmptyMsg.text = getString(R.string.book_store_no_result)
        }
    }

    override fun onItemClick(storeBook: StoreBook) {
        startActivity<StoreBookDetailActivity> {
            putExtra("bookName", storeBook.name)
            putExtra("bookAuthor", storeBook.author)
            putExtra("bookCover", storeBook.coverUrl)
            putExtra("bookIntro", storeBook.intro)
            putExtra("bookDetailUrl", storeBook.detailUrl)
            putExtra("bookSourceUrl", storeBook.sourceUrl)
            putExtra("bookFormats", storeBook.formats.toTypedArray())
        }
    }
}
