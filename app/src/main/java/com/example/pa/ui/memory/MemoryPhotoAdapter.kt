// MemoryPhotoAdapter.kt
package com.example.pa.ui.memory

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R

class MemoryPhotoAdapter(
    private val photoUris: List<Uri>,
    private val listener: OnPhotoClickListener
) : RecyclerView.Adapter<MemoryPhotoAdapter.ViewHolder>() {

    // 回调接口：实现点击后的操作
    interface OnPhotoClickListener {
        fun onPhotoClick(imageUri: Uri)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_memory_photo, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val uri = photoUris[position]
        Glide.with(holder.itemView.context)
            .load(uri)
            .placeholder(R.drawable.placeholder_image)
            .error(R.drawable.error_image)
            .centerCrop()
            .into(holder.imageView)
    }

    override fun getItemCount(): Int = photoUris.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.photo_image)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    listener.onPhotoClick(photoUris[position])
                }
            }
        }
    }
}
