package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnSunburstAmber
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.TelemetryCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StampCustomizerSheet(
    config: StampConfig,
    onDismiss: () -> Unit,
    onTemplateSelected: (StampTemplate) -> Unit,
    onPositionSelected: (StampPosition) -> Unit,
    onToggleAddress: (Boolean) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleDateTime: (Boolean) -> Unit,
    onToggleTelemetry: (Boolean) -> Unit,
    onToggleMapBadge: (Boolean) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onCustomTagChanged: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stamp_studio_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunburstAmber,
                        contentColor = OnSunburstAmber,
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("stamp_sheet_done_button"),
                ) {
                    Text(text = stringResource(R.string.done), fontWeight = FontWeight.Bold)
                }
            }

            // Stamp Template Picker
            SectionHeader(stringResource(R.string.stamp_template_section))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(StampTemplate.entries, key = { it.name }) { template ->
                    val selected = config.template == template
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) SunburstAmber.copy(alpha = 0.14f) else ObsidianSurfaceElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) SunburstAmber else OutlineSubtle,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onTemplateSelected(template) }
                            .padding(12.dp)
                            .testTag("stamp_template_${template.name.lowercase()}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = template.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) SunburstAmber else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SunburstAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = template.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Stamp Position (Top / Bottom)
            if (config.template != StampTemplate.OFF && config.template != StampTemplate.POSTCARD) {
                SectionHeader(stringResource(R.string.stamp_position_section))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PositionChip(
                        label = stringResource(R.string.stamp_position_bottom),
                        selected = config.position == StampPosition.BOTTOM,
                        onClick = { onPositionSelected(StampPosition.BOTTOM) },
                        modifier = Modifier.weight(1f).testTag("stamp_pos_bottom"),
                    )
                    PositionChip(
                        label = stringResource(R.string.stamp_position_top),
                        selected = config.position == StampPosition.TOP,
                        onClick = { onPositionSelected(StampPosition.TOP) },
                        modifier = Modifier.weight(1f).testTag("stamp_pos_top"),
                    )
                }
            }

            // Custom Note / Location Tag
            OutlinedTextField(
                value = config.customTag,
                onValueChange = onCustomTagChanged,
                label = { Text(stringResource(R.string.stamp_custom_tag_label)) },
                placeholder = { Text(stringResource(R.string.stamp_custom_tag_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SunburstAmber,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedLabelColor = SunburstAmber,
                    cursorColor = SunburstAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stamp_custom_tag_input"),
            )

            HorizontalDivider(color = OutlineSubtle)

            // Visible Field Toggles
            SectionHeader(stringResource(R.string.stamp_fields_section))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                StampToggleRow(
                    icon = Icons.Filled.LocationOn,
                    label = stringResource(R.string.stamp_show_address),
                    checked = config.showAddress,
                    onCheckedChange = onToggleAddress,
                    testTag = "toggle_address",
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                StampToggleRow(
                    icon = Icons.Filled.MyLocation,
                    label = stringResource(R.string.stamp_show_coords),
                    checked = config.showCoordinates,
                    onCheckedChange = onToggleCoordinates,
                    testTag = "toggle_coords",
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                StampToggleRow(
                    icon = Icons.Filled.AccessTime,
                    label = stringResource(R.string.stamp_show_datetime),
                    checked = config.showDateTime,
                    onCheckedChange = onToggleDateTime,
                    testTag = "toggle_datetime",
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                StampToggleRow(
                    icon = Icons.Filled.Explore,
                    label = stringResource(R.string.stamp_show_telemetry),
                    checked = config.showTelemetry,
                    onCheckedChange = onToggleTelemetry,
                    testTag = "toggle_telemetry",
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                StampToggleRow(
                    icon = Icons.Filled.Map,
                    label = stringResource(R.string.stamp_show_map_badge),
                    checked = config.showMapBadge,
                    onCheckedChange = onToggleMapBadge,
                    testTag = "toggle_map_badge",
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                StampToggleRow(
                    icon = Icons.Filled.Schedule,
                    label = stringResource(R.string.stamp_24h_clock),
                    checked = config.use24HourFormat,
                    onCheckedChange = onToggle24Hour,
                    testTag = "toggle_24h_clock",
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TelemetryCyan,
        letterSpacing = 1.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun PositionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SunburstAmber.copy(alpha = 0.16f) else ObsidianSurfaceElevated)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) SunburstAmber else OutlineSubtle,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) SunburstAmber else Color.White,
        )
    }
}

@Composable
private fun StampToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) SunburstAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnSunburstAmber,
                checkedTrackColor = SunburstAmber,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = OutlineSubtle,
            ),
        )
    }
}
