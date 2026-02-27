package com.example.pa.ui.select

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R

class PhotoSelectAdapter(private val listener: OnSelectionChangeListener) :
    RecyclerView.Adapter<PhotoSelectAdapter.PhotoViewHolder>() {

    private var photos: MutableList<Uri> = ArrayList()
    private val selectedUris: MutableSet<Uri> = HashSet() // 新增选中状态集合

    // 修改接口为选中状态监听
    interface OnSelectionChangeListener {
        fun onSelectionChanged(selectedCount: Int)
    }

    fun submitList(newPhotos: List<Uri>) {
        photos = ArrayList(newPhotos) // 使用副本保证数据安全
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_photo_selection, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val uri = photos[position]
        val isSelected = selectedUris.contains(uri) // 获取选中状态

        holder.bind(uri, isSelected) // 传递选中状态

        holder.itemView.setOnClickListener {
            toggleSelection(uri) // 切换选中状态
            notifyItemChanged(position) // 局部刷新

            // 通知外部选中数量变化
            listener.onSelectionChanged(selectedUris.size)
        }
    }

    // 新增选中状态切换方法
    private fun toggleSelection(uri: Uri) {
        if (selectedUris.contains(uri)) {
            selectedUris.remove(uri)
        } else {
            selectedUris.add(uri)
        }
    }

    fun restoreSelections(uris: List<Uri>) {
        selectedUris.clear()
        selectedUris.addAll(uris)
        notifyDataSetChanged()
        listener.onSelectionChanged(selectedUris.size)
    }

    override fun getItemCount(): Int = photos.size

    // 新增获取选中项方法
    fun getSelectedUris(): List<Uri> = ArrayList(selectedUris)

    class PhotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivPhoto: ImageView = itemView.findViewById(R.id.iv_photo)
        private val ivCheck: ImageView = itemView.findViewById(R.id.iv_checkbox)
        private val overlay: View = itemView.findViewById(R.id.overlay)

        fun bind(uri: Uri, isSelected: Boolean) {
            // 加载图片
            Glide.with(itemView)
                .load(uri)
                .thumbnail(0.1f)
                .centerCrop()
                .into(ivPhoto)

            // 更新选中状态显示
            updateSelection(isSelected)
        }

        fun updateSelection(isSelected: Boolean) {
            // 关键修改：通过setSelected控制状态
            ivCheck.isSelected = isSelected
            overlay.visibility = if (isSelected) View.VISIBLE else View.INVISIBLE
        }
    }
}
