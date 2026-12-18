package com.developer.chart

import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RadioButton
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import by.kirich1409.viewbindingdelegate.viewBinding
import com.developer.chart.databinding.FragmentChartBinding
import com.developer.common.PATH_EXP
import com.developer.common.Utils
import com.developer.common.Utils.getDate
import com.developer.common.Utils.getYearAge
import com.developer.designsystem.icons.getImageRes
import com.developer.designsystem.launchAndCollectIn
import com.developer.domain.model.History
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IFillFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job

@AndroidEntryPoint
class ChartFragment : Fragment(R.layout.fragment_chart) {
    private val viewBinding by viewBinding(FragmentChartBinding::bind)
    private val viewModel: ChartViewModel by viewModels()
    private val args: ChartFragmentArgs by navArgs()
    private val dateItems: MutableList<String> = mutableListOf()
    private var limit = 7
    private var historiesJob: Job? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupViewModel()
        getLocalHistories(limit)
        viewBinding.radioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (view.findViewById(checkedId) as? RadioButton) {
                viewBinding.week -> getLocalHistories(7)
                viewBinding.month -> getLocalHistories(30)
                viewBinding.year -> getLocalHistories(365)
            }
        }
    }

    private fun setupToolbar() = with(viewBinding) {
        toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
    }

    private fun setupViewModel() = with(viewBinding) {
        getRemoteHistories(getYearAge())
        viewModel.getLocalValuteById(args.valId)

        viewModel.getLocalCurrencyById.launchAndCollectIn(viewLifecycleOwner) { valute ->
            valute?.let {
                val bt = requireContext().getImageRes(it.charCode)
                iconValute.setImageDrawable(bt)
                name.text = it.charCode
                somon.text = it.value
            }
        }
    }

    private fun getRemoteHistories(dates: String) {
        viewModel.getRemoteHistories(dates, getDate(), args.valId, args.charCode, PATH_EXP)
    }

    private fun getLocalHistories(limit: Int) {
        historiesJob?.cancel()
        historiesJob = viewModel.getLocalHistories(args.valId, limit).launchAndCollectIn(viewLifecycleOwner) {
            viewBinding.loading.isVisible = it.isEmpty()
            setCurrencies(it)
        }
    }

    private fun setCurrencies(valutes: List<History>) {
        dateItems.clear()
        dateItems.addAll(valutes.map { it.dates })
        if (valutes.isEmpty()) {
            viewBinding.chart.clear()
            return
        }
        showBarChart(valutes.asReversed())
    }

    private fun showBarChart(valutes: List<History>) = with(viewBinding) {
        val entries = ArrayList<Entry>()
        val lineColor = resolveColor(androidx.appcompat.R.attr.colorPrimary)
        val textColor = resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant)
        val gridColor = resolveColor(com.google.android.material.R.attr.colorOutlineVariant)

        chart.setBackgroundColor(Color.TRANSPARENT)
        chart.description.isEnabled = false
        chart.setTouchEnabled(true)
        chart.isDragEnabled = true
        chart.setScaleEnabled(true)
        chart.setPinchZoom(false)
        chart.setDrawGridBackground(false)
        chart.maxHighlightDistance = 300F

        val y = chart.axisLeft
        y.setLabelCount(6, false)
        y.textColor = textColor
        y.setPosition(YAxis.YAxisLabelPosition.INSIDE_CHART)
        y.setDrawGridLines(true)
        y.gridColor = gridColor
        y.gridLineWidth = 0.8f
        y.axisLineColor = Color.TRANSPARENT
        chart.axisRight.isEnabled = false
        chart.legend.isEnabled = false

        val xAxis: XAxis = viewBinding.chart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.textColor = textColor
        xAxis.setDrawGridLines(false)
        xAxis.axisLineColor = Color.TRANSPARENT
        xAxis.granularity = 1f
        xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                if (valutes.isEmpty()) return ""
                val index = value.toInt().coerceIn(valutes.indices)
                return Utils.dateFormatChart(valutes[index].dates)
            }
        }

        for (i in valutes.indices) {
            val barEntry = Entry(i.toFloat(), valutes[i].value.toFloat())
            entries.add(barEntry)
        }
        val barDataSet = LineDataSet(entries, "rate")
        val data = LineData(barDataSet)
        barDataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
        barDataSet.cubicIntensity = 0.2f
        barDataSet.setDrawFilled(true)
        barDataSet.setDrawCircles(false)
        barDataSet.lineWidth = 2.4f
        barDataSet.circleRadius = 3.5f
        barDataSet.setCircleColor(lineColor)
        barDataSet.highLightColor = lineColor
        barDataSet.color = lineColor
        barDataSet.fillColor = lineColor
        barDataSet.fillAlpha = 48
        barDataSet.setDrawHorizontalHighlightIndicator(false)
        barDataSet.setDrawVerticalHighlightIndicator(false)
        barDataSet.fillFormatter = IFillFormatter { _, _ -> chart.axisLeft.axisMinimum }
        barDataSet.valueTextColor = textColor
        barDataSet.valueTextSize = 12f
        data.setDrawValues(false)
        viewBinding.chart.data = data
        viewBinding.chart.invalidate()
    }

    private fun resolveColor(attrRes: Int): Int {
        val typedValue = TypedValue()
        requireContext().theme.resolveAttribute(attrRes, typedValue, true)
        return typedValue.data
    }
}