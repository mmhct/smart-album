package com.example.pa

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pa.data.cloudRepository.GroupRepository
import com.example.pa.ui.social.SocialPost
import com.example.pa.ui.social.SocialPostAdapter
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SocialTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var mockContext: Context
    @Mock private lateinit var groupRepository: GroupRepository
    @Mock private lateinit var mockView: View
    @Mock private lateinit var mockUsernameText: TextView
    @Mock private lateinit var mockContentText: TextView
    @Mock private lateinit var mockPostImage: ImageView

    private lateinit var postList: MutableList<SocialPost>
    private lateinit var adapter: SocialPostAdapter

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        // 设置 Robolectric 的 Log 模拟
        ShadowLog.stream = System.out

        postList = ArrayList()
        adapter = SocialPostAdapter(postList)

        // 设置模拟视图的findViewById行为
        `when`(mockView.findViewById<TextView>(R.id.textUsername)).thenReturn(mockUsernameText)
        `when`(mockView.findViewById<TextView>(R.id.textContent)).thenReturn(mockContentText)
        `when`(mockView.findViewById<ImageView>(R.id.imagePost)).thenReturn(mockPostImage)
    }

    @Test
    fun testCreateSocialPost() {
        // 测试创建带有本地图片资源的帖子
        val post1 = SocialPost("testUser", "测试内容", R.drawable.sample_image, "测试群组")
        assertEquals("testUser", post1.username)
        assertEquals("测试内容", post1.content)
        assertEquals(R.drawable.sample_image, post1.imageResId)
        assertEquals("测试群组", post1.groupName)
        assertFalse(post1.isUrl)

        // 测试创建带有URL的帖子
        val post2 = SocialPost("testUser", "测试内容", "http://example.com/image.jpg", "测试群组")
        assertEquals("testUser", post2.username)
        assertEquals("测试内容", post2.content)
        assertEquals("http://example.com/image.jpg", post2.imageUrl)
        assertEquals("测试群组", post2.groupName)
        assertTrue(post2.isUrl)
    }

//     @Test
//     public void testSocialPostAdapter() {
//         // 准备测试数据
//         postList.add(new SocialPost("user1", "内容1", R.drawable.sample_image, "群组1"));
//         postList.add(new SocialPost("user2", "内容2", "http://example.com/image.jpg", "群组2"));
//
//         // 测试适配器项目数量
//         assertEquals(2, adapter.getItemCount());
//
//         // 创建ViewHolder
//         SocialPostAdapter.ViewHolder holder = new SocialPostAdapter.ViewHolder(mockView);
//
//         // 测试数据绑定
//         adapter.onBindViewHolder(holder, 0);
//
//         // 验证视图更新
//         verify(mockUsernameText).setText("user1");
//         verify(mockContentText).setText("内容1");
//     }
//
//     @Test
//     public void testGroupRepository() {
//         // 模拟群组数据
//         List<GroupInfo> mockGroups = new ArrayList<>();
//         GroupInfo group1 = new GroupInfo();
//         group1.setId("1");
//         group1.setName("测试群组1");
//         mockGroups.add(group1);
//
//         // 模拟回调
//         GroupRepository.GroupCallback<List<GroupInfo>> callback = mock(GroupRepository.GroupCallback.class);
//
//         // 测试获取群组列表
//         groupRepository.getAvailableGroups(0, 10, callback);
//         verify(callback).onSuccess(mockGroups);
//     }
}
