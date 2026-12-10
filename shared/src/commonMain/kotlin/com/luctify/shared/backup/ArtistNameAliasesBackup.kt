package com.luctify.shared.backup

import com.luctify.shared.constants.ArtistNameAliasesJsonKey
import com.luctify.shared.settings.ArtistNameAliases
import com.luctify.shared.settings.PortableSetting
import com.luctify.shared.settings.PortableSettings
import com.luctify.shared.settings.SettingType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun PortableSettings?.withLegacyArtistNameAliases(serialized: String): PortableSettings {
    val aliases = ArtistNameAliases.deserialize(serialized)
    val settings = this ?: PortableSettings(entries = emptyList())
    return settings.copy(
        entries =
            settings.entries.filterNot { it.key == ArtistNameAliasesJsonKey } +
                PortableSetting(ArtistNameAliasesJsonKey, SettingType.STRING, Json.encodeToString(aliases)),
    )
}
