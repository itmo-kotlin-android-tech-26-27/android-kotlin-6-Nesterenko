package ru.performanceugc.lr3.testsupport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.performanceugc.lr3.data.BriefRepository
import ru.performanceugc.lr3.domain.model.Brief
import ru.performanceugc.lr3.domain.model.BusinessProfile
import ru.performanceugc.lr3.domain.model.Creator

internal class FakeBriefRepository(initialBriefs: List<Brief>) : BriefRepository {
    private val updates = MutableStateFlow(initialBriefs)
    override val briefs = updates.asStateFlow()
    override val creators = emptyList<Creator>()
    override val businesses = MutableStateFlow(emptyList<BusinessProfile>()).asStateFlow()

    fun publish(briefs: List<Brief>) {
        updates.value = briefs
    }

    override fun observeBrief(id: String): Nothing = unsupported()
    override suspend fun findBrief(id: String): Nothing = unsupported()
    override suspend fun insertBrief(brief: Brief): Nothing = unsupported()
    override suspend fun updateBrief(brief: Brief): Nothing = unsupported()
    override suspend fun selectCreator(briefId: String, creatorId: String): Nothing = unsupported()
    override suspend fun deleteBrief(id: String): Nothing = unsupported()
    override fun saveBusiness(profile: BusinessProfile): Nothing = unsupported()

    private fun unsupported(): Nothing = error("The order list only reads the briefs flow.")
}
