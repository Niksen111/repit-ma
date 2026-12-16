package ru.niksen111.repitma.alice.mapper

import org.apache.ibatis.annotations.Mapper
import org.apache.ibatis.annotations.Param

@Mapper
interface AliceLinkMapper {
    fun deleteExpired(@Param("now") now: Long): Int
    fun deleteIneligible(@Param("identity") identity: String): Int
    fun findCode(@Param("identity") identity: String): String?
    fun insertCode(
        @Param("identity") identity: String,
        @Param("code") code: String,
        @Param("expiresAt") expiresAt: Long,
    ): Int

    fun findOwner(@Param("identity") identity: String): String?
    fun isTeacher(@Param("teacherId") teacherId: Long): Boolean
    fun isLinked(@Param("teacherId") teacherId: Long): Boolean
    fun connect(
        @Param("teacherId") teacherId: Long,
        @Param("code") code: String,
        @Param("now") now: Long,
    ): Int

    fun disconnect(@Param("teacherId") teacherId: Long): Int
}
