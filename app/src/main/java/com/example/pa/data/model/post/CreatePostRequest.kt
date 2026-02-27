package com.example.pa.data.model.post

data class CreatePostRequest(
    val imageUrls: Array<String>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CreatePostRequest) return false
        return imageUrls.contentEquals(other.imageUrls)
    }

    override fun hashCode(): Int = imageUrls.contentHashCode()
}
