package com.aicbim.aicbimclientes.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Project(
    val id: Long? = null,
    @SerialName("project_code") val projectCode: String,
    val title: String,
    val discipline: String,
    val status: String,
    val progress: Float,
    @SerialName("delivery_date") val deliveryDate: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("client_feedback") val clientFeedback: String? = null,
    @SerialName("feedback_type") val feedbackType: String? = null,
    @SerialName("feedback_location") val feedbackLocation: String? = null,
    @SerialName("feedback_priority") val feedbackPriority: String? = null,
    @SerialName("current_version") val currentVersion: String? = null,
    @SerialName("contract_number") val contractNumber: String? = null,
    @SerialName("coordinator_name") val coordinatorName: String? = null,
    @SerialName("coordinator_phone") val coordinatorPhone: String? = null,
    @SerialName("viewer_url") val viewerUrl: String? = null,
    @SerialName("report_url") val reportUrl: String? = null
)