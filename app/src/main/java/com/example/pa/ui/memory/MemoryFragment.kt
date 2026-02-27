package com.example.pa.ui.memory

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R

class MemoryFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var memoryAdapter: MemoryAdapter
    private lateinit var memoryViewModel: MemoryViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val rootView = inflater.inflate(R.layout.fragment_memory, container, false)
        recyclerView = rootView.findViewById(R.id.recyclerView_memory)
        recyclerView.layoutManager = LinearLayoutManager(context)
        return rootView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        memoryViewModel = ViewModelProvider(this).get(MemoryViewModel::class.java)

        memoryViewModel.getMemoryVideos().observe(viewLifecycleOwner) { memoryVideos ->
            memoryAdapter = MemoryAdapter(memoryVideos, object : MemoryAdapter.OnMemoryClickListener {
                override fun onMemoryClick(memoryName: String) { // 参数类型需一致
                    // 处理点击逻辑
                    val intent = Intent(context, MemoryDetailActivity::class.java)
                    intent.putExtra("memory_name", memoryName)
                    Log.d("Put memory name", memoryName)
                    startActivity(intent)
                }
            })
            recyclerView.adapter = memoryAdapter
        }
    }
}
