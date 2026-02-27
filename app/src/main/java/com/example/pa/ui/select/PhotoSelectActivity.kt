package com.example.pa.ui.select

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.example.pa.databinding.ActivityMultiSelectBinding

class PhotoSelectActivity : AppCompatActivity() {
    private lateinit var viewModel: PhotoSelectViewModel
    private lateinit var adapter: PhotoSelectAdapter
    private lateinit var binding: ActivityMultiSelectBinding // 使用 View Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMultiSelectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化 ViewModel
        viewModel = ViewModelProvider(this).get(PhotoSelectViewModel::class.java)

        // 初始化点击监听
        binding.backButton.setOnClickListener { finish() }
        binding.btnDone.setOnClickListener { onDoneClicked() }
        binding.btnCopy.setOnClickListener { onCopyClicked() }
        binding.btnMove.setOnClickListener { onMoveClicked() }

        // 初始化 RecyclerView
        setupRecyclerView()

        // 设置数据观察
        setupObservers()

        // 加载数据（示例使用固定值，实际应从 Intent 获取）
        viewModel.loadPhotos("All Photos")
    }

    private fun onDoneClicked() {
        showChoiceLayer()
    }

    private fun showChoiceLayer() {
        binding.maskLayer.visibility = View.VISIBLE
        binding.operationPanel.visibility = View.VISIBLE
    }

    private fun hideChoiceLayer() {
        binding.maskLayer.visibility = View.GONE
        binding.operationPanel.visibility = View.GONE
    }

    private fun onCopyClicked() {
        returnResult("copy")
    }

    private fun onMoveClicked() {
        returnResult("move")
    }

    private fun setupRecyclerView() {
        val layoutManager = GridLayoutManager(this, 3)
        binding.recyclerView.layoutManager = layoutManager

        // 使用改进后的 Adapter
        adapter = PhotoSelectAdapter(object : PhotoSelectAdapter.OnSelectionChangeListener {
            override fun onSelectionChanged(selectedCount: Int) {
                // 直接更新 ViewModel 状态
                viewModel.updateSelectionCount(selectedCount)
            }
        })

        binding.recyclerView.adapter = adapter
    }

    private fun setupObservers() {
        // 观察照片数据
        viewModel.getPhotos().observe(this) { photos ->
            adapter.submitList(photos)
            binding.textNoPhoto.visibility = if (photos.isEmpty()) View.VISIBLE else View.GONE
        }

        // 观察选中状态
        viewModel.getSelectedCount().observe(this) { count ->
            binding.tvSelectedCount.text = count.toString()
            binding.textEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE

            // 更新完成按钮状态
            binding.btnDone.isEnabled = count > 0
            binding.btnDone.animate()
                .alpha(if (count > 0) 1f else 0.5f)
                .setDuration(200)
                .start()
        }
    }

    private fun returnResult(operationType: String) {
        val result = Intent()
        val selectedCount = viewModel.getSelectedCount().value
        if (selectedCount != null && selectedCount > 0) {
            result.putParcelableArrayListExtra("selected_photos", ArrayList<Uri>(adapter.getSelectedUris()))
            result.putExtra("operation_type", operationType)
        }
        setResult(RESULT_OK, result)
        finish()
    }
}
