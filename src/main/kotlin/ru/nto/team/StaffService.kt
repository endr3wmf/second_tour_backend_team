package ru.nto.team

import org.springframework.stereotype.Service

@Service
class StaffService(
    private val staffRepository: StaffRepository
) {
    fun profile(code: String): ProfileDto {
        RequestValidation.validateCode(code)

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")

        return ProfileDto(staff.fullName)
    }
}

