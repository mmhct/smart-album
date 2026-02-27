package com.example.pa.ui.social

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R
import com.example.pa.data.cloudRepository.GroupRepository
import com.example.pa.data.model.group.GroupInfo
import com.example.pa.util.checkLogin
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class SocialFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private var adapter: SocialPostAdapter? = null
    private val postList: MutableList<SocialPost> = ArrayList()
    private val filteredPostList: MutableList<SocialPost> = ArrayList()
    private lateinit var notLoggedInText: TextView
    private lateinit var groupChipGroup: ChipGroup
    private var currentSelectedGroup: String? = null
    private lateinit var groupRepository: GroupRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_social, container, false)

        recyclerView = view.findViewById(R.id.recyclerViewPosts)
        notLoggedInText = view.findViewById(R.id.notLoggedInText)
        groupChipGroup = view.findViewById(R.id.groupChipGroup)

        // 检查用户登录状态
        if (!checkLogin.checkLoginStatus(requireContext())) {
            // 用户未登录，显示提示信息
            recyclerView.visibility = View.GONE
            notLoggedInText.visibility = View.VISIBLE
            groupChipGroup.visibility = View.GONE
            return view
        }

        // 用户已登录，显示帖子列表
        recyclerView.visibility = View.VISIBLE
        notLoggedInText.visibility = View.GONE
        groupChipGroup.visibility = View.VISIBLE

        recyclerView.layoutManager = LinearLayoutManager(context)

        // 初始化 GroupRepository
        groupRepository = GroupRepository()

        // 加载用户已加入的群组
        loadUserGroups()

        return view
    }

    private fun loadUserGroups() {
        groupRepository.getAvailableGroups(0, 10, object : GroupRepository.GroupCallback<List<GroupInfo>> {
            override fun onSuccess(groups: List<GroupInfo>) {
                if (groups.isEmpty()) {
                    Toast.makeText(context, getString(R.string.no_public_groups), Toast.LENGTH_SHORT).show()
                    return
                }

                // 创建群组标签
                createGroupChips(groups)

                // 加载第一个群组的帖子
                if (groups.isNotEmpty()) {
                    loadGroupPosts(groups[0].id)
                }
            }

            override fun onError(errorMessage: String) {
                Toast.makeText(context, getString(R.string.failed_to_get_groups, errorMessage), Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun createGroupChips(groups: List<GroupInfo>) {
        groupChipGroup.removeAllViews()

        // 创建"全部"标签
        val allChip = createChip("全部")
        allChip.isChecked = true
        groupChipGroup.addView(allChip)

        // 为每个群组创建标签
        for (group in groups) {
            val chip = createChip(group.name)
            chip.tag = group.id // 存储群组ID
            groupChipGroup.addView(chip)
        }

        // 设置标签选择监听器
        groupChipGroup.setOnCheckedChangeListener { group, checkedId ->
            val selectedChip = group.findViewById<Chip>(checkedId)
            if (selectedChip != null) {
                val selectedGroup = selectedChip.text.toString()
                if (selectedGroup == "全部") {
                    // 显示所有群组的帖子
                    loadAllGroupPosts(groups)
                } else {
                    // 加载选中群组的帖子
                    val groupId = selectedChip.tag as String
                    loadGroupPosts(groupId)
                }
            }
        }
    }

    private fun loadGroupPosts(groupId: String) {
        groupRepository.getGroupPhotos(groupId, object : GroupRepository.GroupCallback<List<String>> {
            override fun onSuccess(photoUrls: List<String>) {
                postList.clear()
                for (photoUrl in photoUrls) {
                    Log.d("SocialFragment", "单个群组照片URL: $photoUrl")
                    val socialPost = SocialPost(
                        "",
                        getString(R.string.shared_photo),
                        photoUrl,
                        getString(R.string.public_group)
                    )
                    postList.add(socialPost)
                }
                updatePostList()
            }

            override fun onError(errorMessage: String) {
                Log.e("SocialFragment", "获取群组照片失败: $errorMessage")
                Toast.makeText(context, getString(R.string.failed_to_get_photos, errorMessage), Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadAllGroupPosts(groups: List<GroupInfo>) {
        postList.clear()
        for (group in groups) {
            groupRepository.getGroupPhotos(group.id, object : GroupRepository.GroupCallback<List<String>> {
                override fun onSuccess(photoUrls: List<String>) {
                    for (photoUrl in photoUrls) {
                        Log.d("SocialFragment", "所有群组照片URL - 群组[${group.name}]: $photoUrl")
                        val socialPost = SocialPost(
                            "",
                            getString(R.string.shared_photo),
                            photoUrl,
                            group.name
                        )
                        postList.add(socialPost)
                    }
                    updatePostList()
                }

                override fun onError(errorMessage: String) {
                    Log.e("SocialFragment", "获取群组照片失败 - 群组[${group.name}]: $errorMessage")
                    Toast.makeText(context, getString(R.string.failed_to_get_photos, errorMessage), Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun updatePostList() {
        filteredPostList.clear()
        filteredPostList.addAll(postList)
        if (adapter == null) {
            adapter = SocialPostAdapter(filteredPostList)
            recyclerView.adapter = adapter
        } else {
            adapter!!.notifyDataSetChanged()
        }
    }

    private fun createChip(text: String): Chip {
        val chip = Chip(requireContext())
        chip.text = text
        chip.isCheckable = true
        chip.isClickable = true
        return chip
    }
}
