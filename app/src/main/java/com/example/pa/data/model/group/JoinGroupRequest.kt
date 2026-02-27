package com.example.pa.data.model.group

class JoinGroupRequest(
    val invitationCode: String // 如果是私密群组
) {
    private val userId: String? = null // 可选，通常从token获取
}
