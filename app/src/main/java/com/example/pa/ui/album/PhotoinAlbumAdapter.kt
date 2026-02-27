package com.example.pa.ui.album

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R

class PhotoinAlbumAdapter(
    imageList: List<Uri>,
    private val listener: OnPhotoClickListener
) : RecyclerView.Adapter<PhotoinAlbumAdapter.PhotoViewHolder>() {

    private val imageList: MutableList<Uri> = ArrayList(imageList)

    // 定义点击回调接口
    // 回调接口：由外部（比如Fragment）实现点击后的操作
    interface OnPhotoClickListener {
        fun onPhotoClick(imageItem: Uri)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_photo, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val imageItem = imageList[position]
        // 使用 Glide 加载图片
        Glide.with(holder.itemView.context)
            .load(imageItem)
            .placeholder(R.drawable.placeholder_image)
            .error(R.drawable.error_image)
            .centerCrop()
            .into(holder.imageView)
    }

    override fun getItemCount(): Int = imageList.size

    fun updateData(newList: List<Uri>) {
        imageList.clear()
        imageList.addAll(newList)
        notifyDataSetChanged() // 确保在主线程调用
    }

    // 内部的 ViewHolder 实现点击事件，通过接口回调通知外部
    inner class PhotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.image_view)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    listener.onPhotoClick(imageList[position])
                }
            }
        }
    }
}
