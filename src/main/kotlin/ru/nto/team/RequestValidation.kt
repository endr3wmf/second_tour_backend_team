package ru.nto.team
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.time.Clock
// TODO: normalization, strict date parsing and collecting all available field errors.
data class ValidatedCreateRequest(
    val fullName: String,
    val phone: String,
    val organization: String?,
    val purpose: String,
    val validFrom: LocalDateTime,
    val validTo: LocalDateTime
)
object RequestValidation {
    fun validateCode(code: String) {
        if (!code.matches(Regex("[A-Za-z0-9]{4}"))) {
            throw ApiException(400, "Invalid code format")
        }
    }
    fun normalize(value: String?): String? {
        return value?.trim()
    }
    fun addError(
        errors: MutableMap<String, String>,
        field: String,
        message: String
    ) {
        errors[field] = message
    }
    fun validateLength(
        value: String?,
        min: Int,
        max: Int,
        errors: MutableMap<String, String>,
        field: String
    ) {
        if (value == null || value.length !in min..max) {
            addError(errors, field, "Invalid length")
        }
    }
    fun validatePhone(
        value: String?,
        errors: MutableMap<String, String>
    ) {
        if (value == null || !value.matches(Regex("\\+7[0-9]{10}"))) {
            addError(errors, "phone", "Invalid phone format")
        }
    }
    fun normalizeOptional(value: String?): String? {
        val normalized = normalize(value)
        return if (normalized.isNullOrEmpty()) null else normalized
    }
    fun validateOrganization(
        value: String?,
        errors: MutableMap<String, String>
    ) {
        if (value != null && value.length > 150) {
            addError(errors, "organization", "Must be at most 150 characters")
        }
    }
    fun validatePurpose(
        value: String?,
        errors: MutableMap<String, String>
    ) {
        if (value == null || value.length !in 5..200) {
            addError(errors, "purpose", "Must be between 5 and 200 characters")
        }
    }
    private val dateFormatter = DateTimeFormatter
        .ofPattern("uuuu-MM-dd'T'HH:mm:ss", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    fun parseDate(value: String?): LocalDateTime? {
        if (value == null) return null

        return try {
            LocalDateTime.parse(value, dateFormatter)
        } catch (e: Exception) {
            null
        }
    }
    fun validateDates(
        fromValue: String?,
        toValue: String?,
        clock: Clock,
        errors: MutableMap<String, String>
    ): Pair<LocalDateTime?, LocalDateTime?> {
        val from = parseDate(fromValue)
        val to = parseDate(toValue)
        if (from == null) {
            addError(errors, "validFrom", "Invalid date format")
        }
        if (to == null) {
            addError(errors, "validTo", "Invalid date format")
        }
        val now = LocalDateTime.now(clock)
        if (from != null && from.isBefore(now)) {
            addError(errors, "validFrom", "Must not be in the past")
        }
        if (from != null && to != null) {
            if (!to.isAfter(from)) {
                addError(errors, "validTo", "Must be after validFrom")
            }
            if (from.toLocalDate() != to.toLocalDate()) {
                addError(errors, "validTo", "Must be on the same date as validFrom")
            }
        }
        return Pair(from, to)
    }
    fun validateCreateRequest(
        body: CreateRequestBody,
        clock: Clock
    ): ValidatedCreateRequest {
        val fullName = normalize(body.fullName)
        val phone = normalize(body.phone)
        val organization = normalizeOptional(body.organization)
        val purpose = normalize(body.purpose)
        val errors = mutableMapOf<String, String>()

        validateLength(fullName, 5, 150, errors, "fullName")
        validatePhone(phone, errors)
        validateOrganization(organization, errors)
        validatePurpose(purpose, errors)

        val (validFrom, validTo) = validateDates(
            normalize(body.validFrom),
            normalize(body.validTo),
            clock,
            errors
        )
        if (errors.isNotEmpty()) {
            throw ApiException(400, "Validation failed", errors)
        }
        return ValidatedCreateRequest(
            fullName = fullName!!,
            phone = phone!!,
            organization = organization,
            purpose = purpose!!,
            validFrom = validFrom!!,
            validTo = validTo!!
        )
    }
}
