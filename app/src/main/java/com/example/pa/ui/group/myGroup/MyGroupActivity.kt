package com.example.pa.ui.group.myGroup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.NonNull
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R

class MyGroupActivity : AppCompatActivity() {

    private lateinit var groupRecyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var groupAdapter: GroupAdapter
    private val groupList: MutableList<Group> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_group)

        groupRecyclerView = findViewById(R.id.groupRecyclerView)
        progressBar = findViewById(R.id.progressBar)

        // 设置布局管理器
        groupRecyclerView.layoutManager = LinearLayoutManager(this)

        // 初始化适配器
        groupAdapter = GroupAdapter(groupList)
        groupRecyclerView.adapter = groupAdapter

        // 加载群组数据
        loadGroups()
    }

    private fun loadGroups() {
        progressBar.visibility = View.VISIBLE

        // 这里应该是从网络或数据库获取群组列表
        // 模拟数据加载
    }

    // 模拟数据源方法 - 实际项目中替换为真实数据获取逻辑
    private fun getGroupsFromDataSource(): List<Group> {
        return listOf(
            Group("1", "Android开发者", "讨论Android开发技术", 125, R.drawable.icon_social),
            Group("2", "产品经理交流", "产品设计与管理", 89, R.drawable.icon_social),
            Group("3", "UI/UX设计", "设计交流与分享", 76, R.drawable.icon_social)
        )
    }

    // 群组数据模型
    class Group(
        val id: String,
        val name: String,
        val description: String,
        val memberCount: Int,
        val iconResId: Int
    )

    // 适配器
    private inner class GroupAdapter(private val groups: List<Group>) :
        RecyclerView.Adapter<GroupAdapter.GroupViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_group, parent, false)
            return GroupViewHolder(view)
        }

        override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
            val group = groups[position]
//            holder.groupName.setText(group.getName())
//            holder.groupDescription.setText(group.getDescription())
//            holder.memberCount.setText(group.getMemberCount() + "名成员")
//            holder.groupIcon.setImageResource(group.getIconResId())

//            holder.itemView.setOnClickListener { v ->
//                // 处理点击事件，打开群组详情等
//                Toast.makeText(this@MyGroupActivity,
//                        "点击了: " + group.getName(), Toast.LENGTH_SHORT).show()
//            }
        }

        override fun getItemCount(): Int = groups.size

        inner class GroupViewHolder(@NonNull itemView: View) : RecyclerView.ViewHolder(itemView) {
            val groupIcon: ImageView = itemView.findViewById(androidx.core.R.id.icon_group)
            val groupName: TextView = itemView.findViewById(R.id.groupName)
            val groupDescription: TextView = itemView.findViewById(R.id.groupDescription)
            val memberCount: TextView = itemView.findViewById(R.id.memberCount)
        }
    }
}
