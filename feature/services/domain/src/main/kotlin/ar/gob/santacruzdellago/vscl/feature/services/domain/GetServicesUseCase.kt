package ar.gob.santacruzdellago.vscl.feature.services.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Servicios agrupados por categoría, en el orden de [ServiceCategory]; los grupos vacíos no aparecen. */
class GetServicesUseCase(private val repository: ServicesRepository) {
    operator fun invoke(): Flow<Map<ServiceCategory, List<MunicipalService>>> = repository.observeServices()
        .map { services ->
            val byCategory = services.groupBy { it.category }
            ServiceCategory.entries
                .mapNotNull { category -> byCategory[category]?.let { category to it } }
                .toMap()
        }
}
