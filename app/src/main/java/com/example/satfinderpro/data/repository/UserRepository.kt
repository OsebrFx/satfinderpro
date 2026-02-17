package com.example.satfinderpro.data.repository

import android.content.Context
import com.example.satfinderpro.data.database.AppDatabase
import com.example.satfinderpro.data.entity.User
import kotlinx.coroutines.flow.Flow

class UserRepository(context: Context) {
    private val userDao = AppDatabase.getDatabase(context).userDao()

    suspend fun registerUser(user: User): Long {
        return userDao.insert(user)
    }

    suspend fun login(email: String, password: String): User? {
        return userDao.getUserByEmailAndPassword(email, password)
    }

    suspend fun getUserByEmail(email: String): User? {
        return userDao.getUserByEmail(email)
    }

    suspend fun isEmailTaken(email: String): Boolean {
        return userDao.getUserByEmail(email) != null
    }

    fun getAllUsers(): Flow<List<User>> {
        return userDao.getAllUsers()
    }

    suspend fun createTestAccount(): User {
        val existingTest = userDao.getTestAccount()
        if (existingTest != null) {
            return existingTest
        }
        val testUser = User(
            name = "Testeur",
            email = "test@satfinder.com",
            password = "test123",
            isTestAccount = true
        )
        val id = userDao.insert(testUser)
        return testUser.copy(id = id)
    }

    suspend fun getTestAccount(): User? {
        return userDao.getTestAccount()
    }
}
