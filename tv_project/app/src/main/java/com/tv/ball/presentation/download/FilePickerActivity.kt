package com.tv.ball.presentation.download

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.tv.ball.R
import com.tv.ball.databinding.ActivityFilePickerBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class FilePickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFilePickerBinding
    private lateinit var adapter: FilePickerAdapter
    private var currentPath: File = Environment.getExternalStorageDirectory()

    companion object {
        const val EXTRA_FILE_PATH = "file_path"
        const val REQUEST_CODE = 102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFilePickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.surface_card)

        setupViews()
        loadDirectory(currentPath)
    }

    private fun setupViews() {
        // 返回按钮
        binding.btnBack.setOnClickListener {
            navigateUp()
        }

        // RecyclerView
        adapter = FilePickerAdapter(
            onItemClick = { file ->
                if (file.isDirectory) {
                    loadDirectory(file)
                } else {
                    // 选择文件
                    selectFile(file)
                }
            }
        )

        binding.rvFiles.apply {
            layoutManager = LinearLayoutManager(this@FilePickerActivity)
            adapter = this@FilePickerActivity.adapter
        }
    }

    private fun loadDirectory(directory: File) {
        currentPath = directory
        binding.tvPath.text = "路径: ${directory.absolutePath}"
        binding.tvPath.contentDescription = "当前路径：${directory.absolutePath}"

        val listingResult = runCatching { directory.listFiles()?.toList() }
        val files = listingResult.getOrNull().orEmpty()
        val canReadDirectory = listingResult.isSuccess && listingResult.getOrNull() != null
        listingResult.exceptionOrNull()?.let { error ->
            android.util.Log.w("FilePickerActivity", "无法读取目录: ${directory.absolutePath}", error)
        }
            
        // 分类：文件夹在前，文件在后
        val sortedFiles = files.sortedWith(compareBy(
            { !it.isDirectory },
            { it.name.lowercase() }
        ))

        // 添加上级目录选项（如果不是根目录）
        val items = mutableListOf<FileItem>()
        if (directory.parent != null) {
            items.add(FileItem(
                file = directory.parentFile!!,
                name = "..",
                isDirectory = true,
                size = 0,
                lastModified = 0
            ))
        }

        // 添加当前目录的文件和文件夹
        items.addAll(sortedFiles.map { file ->
            FileItem(
                file = file,
                name = file.name,
                isDirectory = file.isDirectory,
                size = if (file.isFile) file.length() else 0,
                lastModified = file.lastModified()
            )
        })

        adapter.submitList(items)
        binding.tvEmptyFiles.visibility =
            if (!canReadDirectory || sortedFiles.isEmpty()) View.VISIBLE else View.GONE
        binding.tvEmptyFiles.text = when {
            !canReadDirectory -> "无法读取此文件夹"
            else -> "此文件夹为空"
        }
    }

    private fun navigateUp() {
        val parent = currentPath.parentFile
        if (parent != null) {
            loadDirectory(parent)
        } else {
            finish()
        }
    }

    private fun selectFile(file: File) {
        val intent = Intent()
        intent.putExtra(EXTRA_FILE_PATH, file.absolutePath)
        setResult(Activity.RESULT_OK, intent)
        finish()
    }

    override fun onBackPressed() {
        navigateUp()
    }
}

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long
)
