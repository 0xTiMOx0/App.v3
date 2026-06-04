package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MistralOcrResponse(
    @Json(name = "pages") val pages: List<MistralOcrPage>,
    @Json(name = "model") val model: String,
    @Json(name = "usage_info") val usageInfo: MistralUsageInfo?
)

@JsonClass(generateAdapter = true)
data class MistralOcrPage(
    @Json(name = "index") val index: Int,
    @Json(name = "markdown") val markdown: String,
    @Json(name = "dimensions") val dimensions: MistralPageDimensions?,
    @Json(name = "images") val images: List<MistralOcrImage>? = null
)

@JsonClass(generateAdapter = true)
data class MistralPageDimensions(
    @Json(name = "height") val height: Double?,
    @Json(name = "width") val width: Double?
)

@JsonClass(generateAdapter = true)
data class MistralOcrImage(
    @Json(name = "id") val id: String,
    @Json(name = "top_left_x") val topLeftX: Double?,
    @Json(name = "top_left_y") val topLeftY: Double?,
    @Json(name = "bottom_right_x") val bottomRightX: Double?,
    @Json(name = "bottom_right_y") val bottomRightY: Double?,
    @Json(name = "image_base64") val imageBase64: String? = null
)

@JsonClass(generateAdapter = true)
data class MistralUsageInfo(
    @Json(name = "pages") val pages: Int?,
    @Json(name = "doc_size") val docSize: Long? = null
)
