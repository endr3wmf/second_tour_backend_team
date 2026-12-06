package ru.nto.team
import java.time.LocalDateTime
import org.springframework.data.jpa.repository.JpaRepository

interface StaffRepository : JpaRepository<Staff, Long> {
    fun findByCode(code: String): Staff?
}
interface PassRequestRepository : JpaRepository<PassRequest, Long>{
    fun findAllByHostIdOrderByValidFromAscIdAsc(hostId: Long): List<PassRequest>
    fun findAllByHostIdAndStatusOrderByValidFromAscIdAsc(
        hostId: Long,
        status: RequestStatus
    ): List<PassRequest>
    fun existsByHostIdAndPhoneAndStatusInAndValidFromLessThanAndValidToGreaterThan(
        hostId: Long,
        phone: String,
        statuses: Collection<RequestStatus>,
        newValidTo: LocalDateTime,
        newValidFrom: LocalDateTime
    ): Boolean
}
