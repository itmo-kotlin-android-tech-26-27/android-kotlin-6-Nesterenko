package ru.performanceugc.lr3.ui.references

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.performanceugc.lr3.data.ProductReferenceRepository
import ru.performanceugc.lr3.domain.model.ReferenceProduct
import ru.performanceugc.lr3.testsupport.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class ReferencesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val store = ViewModelStore()
    private val repository = mockk<ProductReferenceRepository>()
    private val product = ReferenceProduct(1, "Mascara", "Demo Brand", "Product reference", null)

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun startsInLoadingAndShowsProductsAfterResponse() = runTest {
        val response = CompletableDeferred<List<ReferenceProduct>>()
        coEvery { repository.search("mascara") } coAnswers { response.await() }

        val viewModel = createViewModel()
        runCurrent()

        assertSame(ReferencesUiState.Loading, viewModel.state.value)
        coVerify(exactly = 1) { repository.search("mascara") }

        response.complete(listOf(product))
        runCurrent()

        assertEquals(ReferencesUiState.Success(listOf(product)), viewModel.state.value)
    }

    @Test
    fun showsConnectionErrorAfterLoading() = runTest {
        coEvery { repository.search("mascara") } throws IOException("Offline")
        val viewModel = createViewModel()

        assertSame(ReferencesUiState.Loading, viewModel.state.value)
        runCurrent()

        assertEquals(
            ReferencesUiState.Error("Не удалось подключиться к каталогу. Проверь интернет и попробуй снова."),
            viewModel.state.value,
        )
    }

    @Test
    fun showsEmptyWhenRepositoryReturnsNoProducts() = runTest {
        coEvery { repository.search("mascara") } returns emptyList()
        val viewModel = createViewModel()

        runCurrent()

        assertSame(ReferencesUiState.Empty, viewModel.state.value)
    }

    @Test
    fun retryUsesLastSubmittedQueryAndRecoversFromError() = runTest {
        coEvery { repository.search("mascara") } returns emptyList()
        coEvery { repository.search("camera") } throws IOException("Offline") andThen listOf(product)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.search("  camera  ")
        runCurrent()
        assertTrue(viewModel.state.value is ReferencesUiState.Error)
        assertEquals("camera", viewModel.submittedQuery)

        viewModel.retry()
        assertSame(ReferencesUiState.Loading, viewModel.state.value)
        runCurrent()

        assertEquals(ReferencesUiState.Success(listOf(product)), viewModel.state.value)
        coVerify(exactly = 1) { repository.search("mascara") }
        coVerify(exactly = 2) { repository.search("camera") }
    }

    private fun createViewModel(): ReferencesViewModel {
        val factory = viewModelFactory { initializer { ReferencesViewModel(repository, SavedStateHandle()) } }
        return ViewModelProvider.create(store, factory)[ReferencesViewModel::class]
    }
}
