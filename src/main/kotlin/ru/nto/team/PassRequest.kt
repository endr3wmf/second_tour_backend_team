package ru.nto.team

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "pass_request")
class PassRequest(
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @field:ManyToOne(fetch = FetchType.LAZY)
    @field:JoinColumn(name = "host_id", nullable = false)
    var host: Staff,

    @field:Column(name = "full_name", nullable = false, length = 150)
    var fullName: String,

    @field:Column(nullable = false, length = 12)
    var phone: String,

    @field:Column(length = 150)
    var organization: String?,

    @field:Column(nullable = false, length = 200)
    var purpose: String,

    @field:Column(name = "valid_from", nullable = false)
    var validFrom: LocalDateTime,

    @field:Column(name = "valid_to", nullable = false)
    var validTo: LocalDateTime,

    @field:Enumerated(EnumType.STRING)
    @field:Column(nullable = false, length = 20)
    var status: RequestStatus,

    @field:Column(length = 500)
    var comment: String?,

    @field:Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime,

    @field:Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime,
)
