package io.legado.app.ui.bookStore.detail

import android.os.Bundle
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import io.legado.app.R
import io.legado.app.base.VMBaseActivity
import io.legado.app.databinding.ActivityStoreBookDetailBinding
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.theme.primaryColor
import io.legado.app.model.bookStore.BookRecommender
import io.legado.app.model.bookStore.StoreBook
import io.legado.app.ui.bookStore.StoreBookAdapter
import io.legado.app.utils.setEdgeEffectColor
import io.legado.app.utils.startActivity
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 书城书籍详情页
 */
class StoreBookDetailActivity :
    VMBaseActivity<ActivityStoreBookDetailBinding, StoreBookDetailViewModel>(),
    StoreBookAdapter.CallBack {

    override val binding by viewBinding(ActivityStoreBookDetailBinding::inflate)
    override val viewModel by viewModels<StoreBookDetailViewModel>()
    private val recommendAdapter by lazy { StoreBookAdapter(this, this) }
    private val otherVersionsAdapter by lazy { StoreBookAdapter(this, this) }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        initToolbar()
        initView()
        loadDetail()
        loadOtherVersions()
        loadRecommendations()
    }

    private fun initToolbar() {
        binding.titleBar.toolbar.title = intent.getStringExtra("bookName") ?: ""
        setSupportActionBar(binding.titleBar.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initView() {
        binding.scrollView.setEdgeEffectColor(primaryColor)

        val name = intent.getStringExtra("bookName") ?: ""
        val author = intent.getStringExtra("bookAuthor") ?: ""
        val coverUrl = intent.getStringExtra("bookCover")
        val intro = intent.getStringExtra("bookIntro")

        binding.rvRecommend.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvRecommend.adapter = recommendAdapter

        binding.rvOtherVersions.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvOtherVersions.adapter = otherVersionsAdapter

        binding.tvName.text = name
        binding.tvAuthor.text = author
        binding.tvIntro.text = intro ?: ""

        Glide.with(this)
            .load(coverUrl)
            .placeholder(R.drawable.image_cover_default)
            .error(R.drawable.image_cover_default)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(binding.ivCover)

        binding.btnDownload.setOnClickListener {
            showDownloadDialog()
        }
    }

    private fun loadDetail() {
        val detailUrl = intent.getStringExtra("bookDetailUrl") ?: return
        val sourceUrl = intent.getStringExtra("bookSourceUrl") ?: return
        val formats = intent.getStringArrayExtra("bookFormats")?.toList() ?: emptyList()

        viewModel.loadDetail(sourceUrl, detailUrl, formats,
            onSuccess = { detail ->
                binding.progressBar.isVisible = false
                binding.tvFullIntro.text = detail.fullIntro ?: detail.storeBook.intro ?: ""
                binding.tvPublisher.text = detail.publisher ?: ""
                binding.tvPublishDate.text = detail.publishDate ?: ""
                binding.tvIsbn.text = detail.isbn ?: ""

                val availableFormats = detail.downloadLinks.keys.toList()
                if (availableFormats.isNotEmpty()) {
                    binding.btnDownload.isEnabled = true
                    binding.btnDownload.text = getString(R.string.download_format, availableFormats.joinToString("/").uppercase())
                } else {
                    binding.btnDownload.isEnabled = false
                    binding.btnDownload.text = getString(R.string.no_download_available)
                }

                // 更新可用格式
                viewModel.availableFormats = availableFormats
                viewModel.downloadLinks = detail.downloadLinks
            },
            onError = { error ->
                binding.progressBar.isVisible = false
                binding.tvFullIntro.text = intent.getStringExtra("bookIntro") ?: ""
                toastOnUi(error.localizedMessage ?: getString(R.string.error_get_detail))
            }
        )
    }

    private fun showDownloadDialog() {
        val formats = viewModel.availableFormats
        if (formats.isEmpty()) {
            toastOnUi(R.string.no_download_available)
            return
        }

        alert(R.string.select_download_format) {
            items(formats.map { it.uppercase() }) { _, which ->
                val format = formats[which]
                val url = viewModel.downloadLinks[format]
                if (url != null) {
                    startDownload(url, format)
                } else {
                    toastOnUi(R.string.download_url_not_found)
                }
            }
            cancelButton()
        }
    }

    private fun startDownload(url: String, format: String) {
        val name = intent.getStringExtra("bookName") ?: "unknown"
        val fileName = "${name}.$format"
        viewModel.downloadAndImport(url, fileName,
            onProgress = {
                binding.progressBar.isVisible = true
                binding.btnDownload.isEnabled = false
            },
            onSuccess = { book ->
                binding.progressBar.isVisible = false
                binding.btnDownload.isEnabled = true
                toastOnUi(getString(R.string.download_success_added, book.name))
            },
            onError = { error ->
                binding.progressBar.isVisible = false
                binding.btnDownload.isEnabled = true
                toastOnUi(error.localizedMessage ?: getString(R.string.download_failed))
            }
        )
    }

    private fun loadOtherVersions() {
        val bookName = intent.getStringExtra("bookName") ?: return
        val sourceUrl = intent.getStringExtra("bookSourceUrl") ?: return

        lifecycleScope.launch {
            val versions = withContext(IO) {
                viewModel.searchOtherVersions(bookName, sourceUrl)
            }
            if (versions.isNotEmpty()) {
                binding.tvOtherVersionsTitle.isVisible = true
                binding.rvOtherVersions.isVisible = true
                otherVersionsAdapter.submitList(versions)
            }
        }
    }

    private fun loadRecommendations() {
        val bookName = intent.getStringExtra("bookName") ?: return
        val bookAuthor = intent.getStringExtra("bookAuthor") ?: ""
        val sourceUrl = intent.getStringExtra("bookSourceUrl") ?: return

        lifecycleScope.launch {
            val recommendations = withContext(IO) {
                BookRecommender.getRecommendations(bookName, bookAuthor, sourceUrl)
            }
            if (recommendations.isNotEmpty()) {
                binding.tvRecommendTitle.isVisible = true
                binding.rvRecommend.isVisible = true
                recommendAdapter.submitList(recommendations)
            }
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

    override fun onCompatOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
        }
        return super.onCompat.onOptionsItemSelected(item)
    }
}
