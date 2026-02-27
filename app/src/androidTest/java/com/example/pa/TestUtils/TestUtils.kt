package com.example.pa.TestUtils

import java.lang.reflect.Field
import java.lang.reflect.Modifier

object TestUtils {
    @JvmStatic
    @Throws(NoSuchFieldException::class, IllegalAccessException::class)
    fun setFinalField(target: Any, fieldName: String, newValue: Any?) {
        val field = target.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true

        // 移除 final 修饰符
        val modifiersField = Field::class.java.getDeclaredField("modifiers")
        modifiersField.isAccessible = true
        modifiersField.setInt(field, field.modifiers and Modifier.FINAL.inv())

        field.set(target, newValue)
    }
}
