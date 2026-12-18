package com.yunqian.bookmark.data.dao

import androidx.room.*
import com.yunqian.bookmark.data.model.UserScript
import kotlinx.coroutines.flow.Flow

@Dao
interface UserScriptDao {
    @Query("SELECT * FROM user_scripts ORDER BY id ASC")
    fun getAll(): Flow<List<UserScript>>

    @Query("SELECT * FROM user_scripts WHERE enabled = 1")
    suspend fun getEnabled(): List<UserScript>

    @Query("SELECT * FROM user_scripts WHERE id = :id")
    suspend fun getById(id: Long): UserScript?

    @Query("SELECT * FROM user_scripts WHERE id = :id")
    fun getByIdFlow(id: Long): Flow<UserScript?>

    @Query("SELECT * FROM user_scripts WHERE script_id = :scriptId LIMIT 1")
    suspend fun getByScriptId(scriptId: String): UserScript?

    @Query("SELECT * FROM user_scripts WHERE name LIKE '%' || :keyword || '%'")
    fun search(keyword: String): Flow<List<UserScript>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(script: UserScript): Long

    @Update
    suspend fun update(script: UserScript)

    @Delete
    suspend fun delete(script: UserScript)

    @Query("DELETE FROM user_scripts")
    suspend fun deleteAll()

    @Query("UPDATE user_scripts SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
