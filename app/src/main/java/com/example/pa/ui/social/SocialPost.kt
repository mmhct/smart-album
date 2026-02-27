package com.example.pa.ui.social

class SocialPost {
    val username: String
    val content: String
    val imageUrl: String?
    val imageResId: Int
    val groupName: String
    val isUrl: Boolean

    constructor(username: String, content: String, imageResId: Int, groupName: String) {
        this.username = username
        this.content = content
        this.imageResId = imageResId
        this.groupName = groupName
        this.imageUrl = null
        this.isUrl = false
    }

    constructor(username: String, content: String, imageUrl: String, groupName: String) {
        this.username = username
        this.content = content
        this.imageUrl = imageUrl
        this.groupName = groupName
        this.imageResId = 0
        this.isUrl = true
    }
}
