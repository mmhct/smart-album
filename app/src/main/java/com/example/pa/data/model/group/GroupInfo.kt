// GroupInfo.kt
package com.example.pa.data.model.group

class GroupInfo {
    var id: String? = null
    var name: String? = null
    var description: String? = null
    var groupPath: String? = null
    var memberCount: Int = 0

    // 空构造函数用于Gson反序列化
    constructor()

    constructor(name: String, description: String) {
        this.name = name
        this.description = description
        this.memberCount = 1 // 默认创建者为第一个成员
    }
}
