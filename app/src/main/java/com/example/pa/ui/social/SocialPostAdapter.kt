package com.example.pa.ui.social

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.R
import com.example.pa.util.Constants

class SocialPostAdapter(private val postList: List<SocialPost>) :
    RecyclerView.Adapter<SocialPostAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val usernameText: TextView = view.findViewById(R.id.textUsername)
        val contentText: TextView = view.findViewById(R.id.textContent)
        val postImage: ImageView = view.findViewById(R.id.imagePost)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_social_post, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val post = postList[position]
        holder.usernameText.text = post.username
        holder.contentText.text = post.content

        // 加载图片
        var imageUrl = post.imageUrl
        // 如果imageUrl不是完整的URL，添加服务器基础地址
        if (imageUrl != null && !imageUrl.startsWith("http")) {
            imageUrl = Constants.IMAGE_BASE_URL + imageUrl
        }
        Log.d("SocialPostAdapter", "加载图片URL: $imageUrl")

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.sample_image)  // 加载中的占位图
            .error(R.drawable.error_image)         // 加载失败的占位图
            .into(holder.postImage)
    }

    override fun getItemCount(): Int = postList.size
}
