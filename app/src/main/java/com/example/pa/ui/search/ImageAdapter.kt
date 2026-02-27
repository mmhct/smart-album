package com.example.pa.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R

class ImageAdapter(private var imagePaths: List<String>) :
    RecyclerView.Adapter<ImageAdapter.ImageViewHolder>() {

    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response
     */

    private var listener: OnImageClickListener? = null

    // 点击事件接口
    interface OnImageClickListener {
        fun onImageClick(imagePath: String)
    }

    // 提供给外部设置点击监听器的方法
    fun setOnImageClickListener(listener: OnImageClickListener) {
        this.listener = listener
    }

    fun updateImages(newImagePaths: List<String>) {
        imagePaths = newImagePaths
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_image, parent, false)
        return ImageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val imagePath = imagePaths[position]
        Glide.with(holder.itemView.context)
            .load(imagePath)
            .into(holder.imageView)
    }

    override fun getItemCount(): Int = imagePaths.size

    // 内部 ViewHolder 类，实现点击事件
    inner class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.imageView)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener!!.onImageClick(imagePaths[position])
                }
            }
        }
    }
}
