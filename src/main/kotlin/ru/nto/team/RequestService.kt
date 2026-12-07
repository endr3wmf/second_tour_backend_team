package ru.nto.team

import org.springframework.transaction.annotation.Transactional
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit


@Service
class RequestService(
private val staffRepository: StaffRepository,
private val passRequestRepository: PassRequestRepository,
private val clock: Clock
) {
    fun list(code: String, status: String?): List<RequestListDto> {
        RequestValidation.validateCode(code)

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")
        val requests = if (status == null) {
            passRequestRepository.findAllByHostIdOrderByValidFromAscIdAsc(staff.id)
        } else {
            val requestStatus = try {
                RequestStatus.valueOf(status)
            } catch (e: IllegalArgumentException) {
                throw ApiException(400, "Invalid status")
            }

            passRequestRepository.findAllByHostIdAndStatusOrderByValidFromAscIdAsc(
                staff.id,
                requestStatus
            )
        }
        return requests.map { request ->
            RequestListDto(
                id = request.id,
                fullName = request.fullName,
                validFrom = request.validFrom,
                validTo = request.validTo,
                status = request.status
            )
        }
    }
    fun details(code: String, id: Long): RequestDetailsDto {
        RequestValidation.validateCode(code)

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")
        val request = passRequestRepository.findById(id)
            .orElseThrow { ApiException(404, "Request not found") }

        if (request.host.id != staff.id) {
            throw ApiException(404, "Request not found")
        }
        return RequestDetailsDto(
            id = request.id,
            fullName = request.fullName,
            phone = request.phone,
            organization = request.organization,
            purpose = request.purpose,
            validFrom = request.validFrom,
            validTo = request.validTo,
            status = request.status,
            comment = request.comment,
            createdAt = request.createdAt,
            updatedAt = request.updatedAt
        )
    }
    @Transactional
    fun create(code: String, body: CreateRequestBody): RequestDetailsDto {
        // Spring has already parsed the JSON body before calling this method.
        // The API contract requires code/authentication checks before field validation.
        RequestValidation.validateCode(code)

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")

        val validated = RequestValidation.validateCreateRequest(body, clock)
        val duplicate = passRequestRepository
            .existsByHostIdAndPhoneAndStatusInAndValidFromLessThanAndValidToGreaterThan(
                hostId = staff.id,
                phone = validated.phone,
                statuses = listOf(
                    RequestStatus.PENDING,
                    RequestStatus.APPROVED
                ),
                newValidTo = validated.validTo,
                newValidFrom = validated.validFrom
            )

        if (duplicate) {
            throw ApiException(409, "Duplicate request")
        }
        val now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)

        val request = PassRequest(
            host = staff,
            fullName = validated.fullName,
            phone = validated.phone,
            organization = validated.organization,
            purpose = validated.purpose,
            validFrom = validated.validFrom,
            validTo = validated.validTo,
            status = RequestStatus.PENDING,
            comment = null,
            createdAt = now,
            updatedAt = now
        )
        val saved = passRequestRepository.save(request)
        return RequestDetailsDto(
            id = saved.id,
            fullName = saved.fullName,
            phone = saved.phone,
            organization = saved.organization,
            purpose = saved.purpose,
            validFrom = saved.validFrom,
            validTo = saved.validTo,
            status = saved.status,
            comment = saved.comment,
            createdAt = saved.createdAt,
            updatedAt = saved.updatedAt
        )
    }
    @Transactional
    fun cancel(code: String, id: Long): RequestDetailsDto {
        RequestValidation.validateCode(code)

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")

        val request = passRequestRepository.findById(id)
            .orElseThrow { ApiException(404, "Request not found") }
        if (request.host.id != staff.id) {
            throw ApiException(404, "Request not found")
        }
        if (request.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }
        request.status = RequestStatus.CANCELLED
        request.updatedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        return RequestDetailsDto(
            id = request.id,
            fullName = request.fullName,
            phone = request.phone,
            organization = request.organization,
            purpose = request.purpose,
            validFrom = request.validFrom,
            validTo = request.validTo,
            status = request.status,
            comment = request.comment,
            createdAt = request.createdAt,
            updatedAt = request.updatedAt
        )
    }

    @Transactional
    fun decide(id: Long, body: DecisionBody): RequestDetailsDto {
        val request = passRequestRepository.findById(id)
            .orElseThrow { ApiException(404, "Request not found") }
        val targetStatus = try {
            RequestStatus.valueOf(body.status?.trim() ?: "")
        } catch (e: IllegalArgumentException) {
            throw ApiException(
                400,
                "Validation failed",
                mapOf("status" to "Invalid status")
            )
        }

        if (targetStatus !in listOf(RequestStatus.APPROVED, RequestStatus.REJECTED)) {
            throw ApiException(
                400,
                "Validation failed",
                mapOf("status" to "Invalid status")
            )
        }
        val comment = if (targetStatus == RequestStatus.REJECTED) {
            val normalized = body.comment?.trim()

            if (normalized.isNullOrEmpty() || normalized.length > 500) {
                throw ApiException(
                    400,
                    "Validation failed",
                    mapOf("comment" to "Must be between 1 and 500 characters")
                )
            }

            normalized
        } else {
            null
        }
        if (request.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }
        request.status = targetStatus
        request.comment = comment
        request.updatedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        return RequestDetailsDto(
            id = request.id,
            fullName = request.fullName,
            phone = request.phone,
            organization = request.organization,
            purpose = request.purpose,
            validFrom = request.validFrom,
            validTo = request.validTo,
            status = request.status,
            comment = request.comment,
            createdAt = request.createdAt,
            updatedAt = request.updatedAt
        )
    }
}
