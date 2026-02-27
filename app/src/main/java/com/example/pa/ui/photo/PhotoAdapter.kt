package com.example.pa.ui.photo

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R

class PhotoAdapter(
    uriList: List<Uri>,
    private val listener: OnPhotoClickListener
) : RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder>() {

    // 内部持有图片数据列表
    private val uriList: MutableList<Uri> = ArrayList(uriList)

    // 回调接口：由外部（比如Fragment）实现点击后的操作
    interface OnPhotoClickListener {
        fun onPhotoClick(uri: Uri)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_photo, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val uri = uriList[position]
        // 使用 Glide 加载图片
        Glide.with(holder.itemView.context)
            .load(uri)
            .placeholder(R.drawable.placeholder_image)
            .error(R.drawable.error_image)
            .centerCrop()
            .into(holder.imageView)
    }

    override fun getItemCount(): Int = uriList.size

    // 更新数据方法：外部可以调用此方法来刷新图片列表
    fun updateData(uriList: List<Uri>) {
        this.uriList.clear()
        this.uriList.addAll(uriList)
        notifyDataSetChanged() // 确保在主线程调用
    }

    // 内部的 ViewHolder 实现点击事件，通过接口回调通知外部
    inner class PhotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.image_view)
        val buttonDelete: Button = itemView.findViewById(R.id.btn_delete)  // 绑定删除按钮

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    listener.onPhotoClick(uriList[position])
                }
            }
        }
    }
}
