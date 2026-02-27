package com.example.pa.ui.memory

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pa.MyApplication
import com.example.pa.R
import com.example.pa.data.Daos.MemoryVideoDao.MemoryVideo
import com.example.pa.data.FileRepository

class MemoryAdapter(
    private val memoryList: List<MemoryVideo>,
    private val listener: OnMemoryClickListener
) : RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder>() {

    private val fileRepository: FileRepository = MyApplication.getInstance().fileRepository

    interface OnMemoryClickListener {
        fun onMemoryClick(memoryName: String) // 根据实际类型调整
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_memory_card, parent, false)
        return MemoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: MemoryViewHolder, position: Int) {
        val memory = memoryList[position]
        holder.textTheme.text = memory.theme
        holder.textAlbumName.text = memory.name
        holder.textAlbumDate.text = memory.createdTime

        Glide.with(holder.itemView.context)
            .load(fileRepository.getAlbumCover(memory.name)) // Glide 可以加载 Uri 字符串
            .placeholder(R.drawable.placeholder_image) // 占位图
            .error(R.drawable.error_image)         // 错误图
            .centerCrop()
            .into(holder.imageCover)

        holder.itemView.setOnClickListener {
            listener.onMemoryClick(memory.name)
        }
    }

    override fun getItemCount(): Int = memoryList.size

    class MemoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textTheme: TextView = itemView.findViewById(R.id.text_theme)
        val imageCover: ImageView = itemView.findViewById(R.id.image_cover)
        val textAlbumName: TextView = itemView.findViewById(R.id.text_album_name)
        val textAlbumDate: TextView = itemView.findViewById(R.id.text_album_date)
    }
}
