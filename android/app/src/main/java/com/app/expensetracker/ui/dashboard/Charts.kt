package com.app.expensetracker.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.expensetracker.R
import com.app.expensetracker.model.ReasonTotal
import com.app.expensetracker.model.Saving
import com.app.expensetracker.model.WeeklySpending
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatAriaryCompact
import com.app.expensetracker.ui.common.formatMonth
import com.app.expensetracker.ui.common.formatWeek
import com.app.expensetracker.ui.theme.ForecastOrange
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.VicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.ColumnCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Two columns a week. Touch one to see its exact amounts. */
@Composable
fun WeeklySpendingChart(weeks: List<WeeklySpending>) {
    val spentLabel = stringResource(R.string.withdrawals_spent)
    val forecastLabel = stringResource(R.string.withdrawals_with_forecast)
    val spentColor = MaterialTheme.colorScheme.primary

    val model = remember(weeks) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build {
                series(weeks.map { it.spent })
                series(weeks.map { it.withForecast })
            },
        )
    }
    val fixedZoom = remember { Zoom.fixed() }
    val description = weeks.map {
        stringResource(
            R.string.dashboard_weekly_description,
            formatWeek(it.monday),
            formatAriary(it.spent),
            formatAriary(it.withForecast),
        )
    }.joinToString("\n")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(spentColor, spentLabel)
            LegendItem(ForecastOrange, forecastLabel)
        }
        Chart(
            model = model,
            values = weeks.flatMap { listOf(it.spent, it.withForecast) },
            layer = rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                    rememberLineComponent(Fill(spentColor), COLUMN_WIDTH, ColumnShape),
                    rememberLineComponent(Fill(ForecastOrange), COLUMN_WIDTH, ColumnShape),
                ),
                groupSpacing = 18.dp,
                stackSpacing = 2.dp,
            ),
            // On two lines, so that every week of a month has room for its label.
            labels = weeks.map { formatWeek(it.monday).replace("– ", "–\n") },
            labelLines = 2,
            // Columns keep their width: they scroll when there are many and aren't stretched when there are few.
            zoomState = rememberVicoZoomState(
                zoomEnabled = false,
                initialZoom = fixedZoom,
                minZoom = fixedZoom,
                maxZoom = fixedZoom,
            ),
            description = description,
            markerText = { index ->
                weeks.getOrNull(index)?.let {
                    "$spentLabel ${formatAriary(it.spent)}\n$forecastLabel ${formatAriary(it.withForecast)}"
                }
            },
        )
    }
}

/** One point for each recorded saving, starting at the latest. */
@Composable
fun SavingsChart(savings: List<Saving>) {
    val color = MaterialTheme.colorScheme.primary
    val model = remember(savings) {
        CartesianChartModel(LineCartesianLayerModel.build { series(savings.map { it.amount }) })
    }
    val point = rememberShapeComponent(
        fill = Fill(color),
        shape = CircleShape,
        strokeFill = Fill(MaterialTheme.colorScheme.surface),
        strokeThickness = 2.dp,
    )
    val months = savings.map { formatMonth(it.month) }

    Chart(
        model = model,
        values = savings.map { it.amount },
        layer = rememberLineCartesianLayer(
            lineProvider = LineCartesianLayer.LineProvider.series(
                LineCartesianLayer.rememberLine(
                    fill = LineCartesianLayer.LineFill.single(Fill(color)),
                    stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
                    pointProvider = LineCartesianLayer.PointProvider.single(
                        LineCartesianLayer.Point(point, size = 12.dp),
                    ),
                ),
            ),
            pointSpacing = 64.dp,
        ),
        labels = months,
        description = savings.zip(months) { saving, month -> "$month: ${formatAriary(saving.amount)}" }
            .joinToString("\n"),
        markerText = { index -> savings.getOrNull(index)?.let { "${months[index]}\n${formatAriary(it.amount)}" } },
        startAtEnd = true,
    )
}

/** Bars drawn as plain boxes, because Vico has no horizontal bars and long reasons need the full width. */
@Composable
fun TopReasonsChart(reasons: List<ReasonTotal>) {
    val largest = reasons.maxOfOrNull { it.amount } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        reasons.forEach { (reason, amount) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(reason, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(formatAriary(amount), style = MaterialTheme.typography.labelLarge)
                }
                Box(
                    Modifier
                        .fillMaxWidth((amount / largest).toFloat())
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)),
                )
            }
        }
    }
}

/**
 * The axes, marker and scrolling both charts share. The x values are the
 * indices of [labels].
 *
 * @param description every value as text, for screen readers.
 */
@Composable
private fun Chart(
    model: CartesianChartModel,
    values: List<Double>,
    layer: CartesianLayer<*>,
    labels: List<String>,
    description: String,
    markerText: (Int) -> String?,
    labelLines: Int = 1,
    zoomState: VicoZoomState = rememberVicoZoomState(zoomEnabled = false),
    startAtEnd: Boolean = false,
) {
    val axisLabel = rememberAxisLabelComponent(
        style = TextStyle(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        ),
        lineCount = labelLines,
    )
    val line = Fill(MaterialTheme.colorScheme.outlineVariant)
    val end = if (startAtEnd) Scroll.Absolute.End else Scroll.Absolute.Start

    CartesianChartHost(
        chart = rememberCartesianChart(
            layer,
            startAxis = VerticalAxis.rememberStart(
                line = null,
                tick = null,
                label = axisLabel,
                guideline = rememberAxisGuidelineComponent(fill = line, shape = RectangleShape),
                itemPlacer = remember(values) { VerticalAxis.ItemPlacer.step({ gridStep(values) }) },
                valueFormatter = remember {
                    CartesianValueFormatter { _, value, _ -> formatAriaryCompact(value) }
                },
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                line = rememberAxisLineComponent(fill = line),
                tick = null,
                guideline = null,
                label = axisLabel,
                valueFormatter = remember(labels) {
                    // Vico refuses blank labels, and may ask for one outside the data.
                    CartesianValueFormatter { _, x, _ -> labels.getOrNull(x.toInt()) ?: "–" }
                },
            ),
            marker = rememberValueMarker(markerText),
        ),
        model = model,
        scrollState = rememberVicoScrollState(initialScroll = end),
        zoomState = zoomState,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        chartAreaHeight = 200.dp,
    )
}

@Composable
private fun rememberValueMarker(text: (Int) -> String?): DefaultCartesianMarker {
    val colors = MaterialTheme.colorScheme
    return rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            style = TextStyle(color = colors.inverseOnSurface, fontSize = 12.sp),
            lineCount = 2,
            padding = Insets(horizontal = 8.dp, vertical = 6.dp),
            background = rememberShapeComponent(Fill(colors.inverseSurface), RoundedCornerShape(6.dp)),
        ),
        valueFormatter = { _, targets ->
            val target = targets.first { it is ColumnCartesianLayerMarkerTarget || it is LineCartesianLayerMarkerTarget }
            text(target.x.toInt()).orEmpty()
        },
        labelPosition = DefaultCartesianMarker.LabelPosition.AroundPoint,
        guideline = rememberAxisGuidelineComponent(fill = Fill(colors.outline), shape = RectangleShape),
    )
}

@Composable
private fun LegendItem(color: Color, label: String, dotSize: Dp = 10.dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(dotSize).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private val COLUMN_WIDTH = 16.dp
private val ColumnShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)

/** Splits the axis, which always includes 0, in at most five round steps: 1, 2 or 5 times a power of ten. */
internal fun gridStep(values: List<Double>): Double? {
    val span = max(values.max(), 0.0) - min(values.min(), 0.0)
    if (span == 0.0) return null
    val smallest = span / 5
    val power = 10.0.pow(floor(log10(smallest)))
    return listOf(1, 2, 5, 10).map { it * power }.first { it >= smallest }
}
