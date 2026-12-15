package ar.gob.santacruzdellago.vscl.feature.news.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetLatestNoticesUseCaseTest {

    private val notices = (1..3).map { Notice("n$it", "Aviso $it", listOf("Texto")) }
    private val repository = object : NewsRepository {
        override fun observeNotices(): Flow<List<Notice>> = flowOf(notices)
        override fun observeNotice(id: String): Flow<Notice?> = flowOf(notices.find { it.id == id })
        override suspend fun refresh(): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `sin limite devuelve todos y con limite los primeros`() = runTest {
        val useCase = GetLatestNoticesUseCase(repository)
        assertEquals(3, useCase().first().size)
        assertEquals(listOf("n1", "n2"), useCase(limit = 2).first().map { it.id })
    }
}
