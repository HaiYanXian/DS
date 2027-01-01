package com.wdsdgjx1.ds.core.data.repo

import com.wdsdgjx1.ds.core.data.db.CountdownDao
import com.wdsdgjx1.ds.core.data.db.CountdownEventEntity
import kotlinx.coroutines.flow.Flow

class CountdownRepository(private val dao: CountdownDao) {
    fun observeAll(): Flow<List<CountdownEventEntity>> = dao.observeAll()

    suspend fun add(title: String, targetDate: Long, remindEnabled: Boolean = false): Long {
        val t = title.trim()
        require(t.isNotEmpty()) { "title blank" }
        return dao.upsert(CountdownEventEntity(title = t, targetDate = targetDate, remindEnabled = remindEnabled))
    }

    suspend fun remove(id: Long) = dao.delete(id)
}
