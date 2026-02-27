package com.example.pa.ui.social

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.pa.R

class PostCreateFragment : Fragment() {

    private lateinit var editTextContent: EditText
    private lateinit var buttonPost: Button
    private lateinit var imagePreview: ImageView
    private var selectedImageUri: Uri? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_post_create, container, false)

        editTextContent = view.findViewById(R.id.editTextContent)
        buttonPost = view.findViewById(R.id.buttonPost)
        imagePreview = view.findViewById(R.id.imagePreview)

        // 获取传入的图片 URI
        val args = arguments
        if (args != null) {
            selectedImageUri = args.getParcelable("imageUri")
            if (selectedImageUri != null) {
                // 显示图片预览
                Glide.with(this)
                    .load(selectedImageUri)
                    .into(imagePreview)
                imagePreview.visibility = View.VISIBLE
            }
        }

        buttonPost.setOnClickListener { publishPost() }

        return view
    }

    private fun publishPost() {
        val content = editTextContent.text.toString().trim()

        if (content.isEmpty() && selectedImageUri == null) {
            Toast.makeText(context, "请输入内容或选择一张照片", Toast.LENGTH_SHORT).show()
            return
        }

        // TODO: 实现发布帖子的逻辑
        // 这里可以调用 API 上传图片和内容
        Toast.makeText(context, "发布成功！", Toast.LENGTH_SHORT).show()

        // 清空内容和图片
        editTextContent.setText("")
        imagePreview.setImageDrawable(null)
        imagePreview.visibility = View.GONE
        selectedImageUri = null

        // 关闭当前页面
        activity?.finish()
    }
}
