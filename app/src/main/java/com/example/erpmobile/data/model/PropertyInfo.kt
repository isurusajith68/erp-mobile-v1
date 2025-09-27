package com.example.erpmobile.data.model

data class PropertyInfoResponse(
    val success: Boolean,
    val data: PropertyInfo?,
    val tags: List<Int> = emptyList()
)

data class PropertyInfo(
    val id: Int,
    val name: String?,
    val email: String?,
    val address1: String?,
    val address2: String?,
    val city_id: Int?,
    val country_id: Int?,
    val Province_id: Int?,
    val mobile: String?,
    val telephone: String?,
    val webtemplate_id: Int?,
    val url: String?,
    val timezone: String?,
    val postalcode: String?,
    val locationdescription: String?,
    val joined_date: String?,
    val expiry_date: String?,
    val propertytype_id: Int?,
    val created_by: Int?,
    val updated_by: Int?,
    val deleted: Boolean,
    val logo: String?,
    val createdate: String?
)

data class TagsResponse(
    val success: Boolean,
    val data: List<TagGroup>
)

data class TagGroup(
    val taggroup_id: Int,
    val taggroup_name: String,
    val tags: List<Tag>
)

data class Tag(
    val tag_id: Int,
    val tag_name: String
)