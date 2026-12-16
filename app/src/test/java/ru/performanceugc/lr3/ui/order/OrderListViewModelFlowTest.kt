package ru.performanceugc.lr3.ui.order

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.performanceugc.lr3.domain.model.Brief
import ru.performanceugc.lr3.domain.model.OrderStatus
import ru.performanceugc.lr3.domain.model.Rubles
import ru.performanceugc.lr3.testsupport.FakeBriefRepository
import ru.performanceugc.lr3.testsupport.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class OrderListViewModelFlowTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val store = ViewModelStore()

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun emitsLoadingThenEmptyThenOrderAndApproval() = runTest {
        val draft = Brief("draft", "New brief", "Mug", "Show the material", Rubles(2_000))
        val order = draft.copy(id = "order", selectedCreatorId = "creator-1")
        val approved = order.copy(orderStatus = OrderStatus.APPROVED)
        val repository = FakeBriefRepository(listOf(draft))
        val factory = viewModelFactory { initializer { OrderListViewModel(repository) } }
        val viewModel = ViewModelProvider.create(store, factory)[OrderListViewModel::class]
        val states = mutableListOf<OrderListUiState>()

        backgroundScope.launch { viewModel.state.take(4).toList(states) }
        runCurrent()
        repository.publish(listOf(draft, order))
        runCurrent()
        repository.publish(listOf(draft, approved))
        runCurrent()

        assertEquals(
            listOf(
                OrderListUiState(),
                OrderListUiState(isLoading = false),
                OrderListUiState(orders = listOf(order), isLoading = false),
                OrderListUiState(orders = listOf(approved), isLoading = false),
            ),
            states,
        )
    }
}
