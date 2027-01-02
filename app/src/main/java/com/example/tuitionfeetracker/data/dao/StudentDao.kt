package com.example.tuitionfeetracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.tuitionfeetracker.data.entity.StudentEntity
import com.example.tuitionfeetracker.data.entity.StudentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllStudents(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE status = :status ORDER BY name COLLATE NOCASE ASC")
    suspend fun getStudentsByStatus(status: StudentStatus): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
    fun observeStudentById(studentId: Long): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
    suspend fun getStudentById(studentId: Long): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET status = :status, updatedAt = :updatedAt WHERE id = :studentId")
    suspend fun updateStudentStatus(studentId: Long, status: StudentStatus, updatedAt: Long)

    @Query("UPDATE students SET status = :status, updatedAt = :updatedAt WHERE id IN (:studentIds)")
    suspend fun updateStudentsStatus(studentIds: List<Long>, status: StudentStatus, updatedAt: Long)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: Long)

    @Query("DELETE FROM students WHERE id IN (:studentIds)")
    suspend fun deleteStudentsByIds(studentIds: List<Long>)

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()
}
