// PhotoFragment.kt
package com.example.pa.ui.photo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R
import java.util.ArrayList

class PhotoFragment : Fragment(), PhotoAdapter.OnPhotoClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var photoAdapter: PhotoAdapter
    private lateinit var photoViewModel: PhotoViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val root = inflater.inflate(R.layout.fragment_photo, container, false)

        // 设置 RecyclerView 网格布局，每行3个
        recyclerView = root.findViewById(R.id.recycler_view)
        recyclerView.layoutManager = GridLayoutManager(context, 3)

        // 初始化适配器，初始数据为空，由 ViewModel 提供
        photoAdapter = PhotoAdapter(ArrayList(), this)
        recyclerView.adapter = photoAdapter

        // 获取 ViewModel 实例，并观察图片列表的 LiveData
        photoViewModel = ViewModelProvider(this).get(PhotoViewModel::class.java)
        photoViewModel.initFileRepository(requireContext())
        photoViewModel.getURiList().observe(viewLifecycleOwner) { images ->
            // 当数据更新时，刷新适配器的数据
            photoAdapter.updateData(images)
        }

        // 直接从文件系统里面读取 DCIM/Camera文件夹下的All Photos
        photoViewModel.loadURIFromRepository()

        return root
    }

    // 实现点击事件回调，处理图片点击后跳转到大图展示页面
    override fun onPhotoClick(uri: Uri) {
        val context: Context? = context
        if (context != null) {
            val intent = Intent(context, PhotoDetailActivity::class.java)
            intent.putExtra("Uri", uri)

            startActivity(intent)

            // 添加Activity过渡动画
            activity?.overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        }
    }
}
