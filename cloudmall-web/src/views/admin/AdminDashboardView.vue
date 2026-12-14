<template>
  <div class="dashboard">
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-extra">{{ card.extra }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <el-card header="近 7 天销售额趋势">
          <div ref="salesChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card header="订单状态分布">
          <div ref="statusChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <el-card header="近 7 天订单量">
          <div ref="orderChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card header="商品销量 Top 10">
          <div ref="productChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-alert
      v-if="degraded"
      type="info"
      :closable="false"
      title="部分图表数据暂不可用（统计服务或下游指标接口异常），已降级为占位数据"
      style="margin-top: 16px;"
    />
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import { adminStatsApi } from '@/api/operation'
import { adminOrderApi } from '@/api/order'
import { formatMoney } from '@/utils/format'

const salesChartRef = ref(null)
const statusChartRef = ref(null)
const orderChartRef = ref(null)
const productChartRef = ref(null)
const degraded = ref(false)
const cards = ref([
  { label: '今日销售额', value: '-', extra: '' },
  { label: '今日订单量', value: '-', extra: '' },
  { label: '今日新增用户', value: '-', extra: '' },
  { label: '今日支付订单', value: '-', extra: '' }
])

const charts = []

function initChart(el, option) {
  if (!el) {
    return
  }
  const chart = echarts.init(el)
  chart.setOption(option)
  charts.push(chart)
}

function safeDateLabel(date) {
  return String(date || '').slice(5)
}

async function loadDashboard() {
  let data = {}
  try {
    const res = await adminStatsApi.dashboard()
    data = res.data || {}
  } catch (e) {
    degraded.value = true
  }
  const today = data.today || {}
  cards.value = [
    { label: '今日销售额', value: formatMoney(today.paidAmount || 0), extra: `订单 ${today.orderCount ?? 0} 笔` },
    { label: '今日订单量', value: today.orderCount ?? 0, extra: `取消 ${today.canceledCount ?? 0} 笔` },
    { label: '今日新增用户', value: today.newUserCount ?? 0, extra: '来自用户服务统计' },
    { label: '今日取消订单', value: today.canceledCount ?? 0, extra: `统计日期 ${today.statDate || '-'}` }
  ]

  const recent = data.recent || []
  const dates = recent.map((item) => safeDateLabel(item.statDate))
  const sales = recent.map((item) => Number(item.paidAmount || 0))
  const orders = recent.map((item) => Number(item.orderCount || 0))

  initChart(salesChartRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value' },
    series: [
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.15 },
        data: sales,
        itemStyle: { color: '#409eff' }
      }
    ]
  })

  initChart(orderChartRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '订单量',
        type: 'bar',
        barMaxWidth: 32,
        data: orders,
        itemStyle: { color: '#67c23a', borderRadius: [4, 4, 0, 0] }
      }
    ]
  })

  const hotProducts = data.hotProducts || []
  const names = hotProducts.map((item) => item.name || `商品#${item.id}`)
  const values = hotProducts.map((item) => Number(item.sales || 0))
  initChart(productChartRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 30, bottom: 70 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: 30, fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '销量',
        type: 'bar',
        barMaxWidth: 28,
        data: values,
        itemStyle: { color: '#e6a23c', borderRadius: [4, 4, 0, 0] }
      }
    ]
  })

  let records = []
  try {
    const res = await adminOrderApi.statusDistribution()
    records = res.data || []
  } catch (e) {
    degraded.value = true
  }
  initChart(statusChartRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        name: '订单状态',
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['50%', '45%'],
        data: records.map((item) => ({ name: item.statusDesc || `状态${item.status}`, value: item.count || 0 })),
        label: { formatter: '{b}\n{c}' }
      }
    ]
  })
}

function handleResize() {
  charts.forEach((chart) => chart.resize())
}

onMounted(async () => {
  await nextTick()
  await loadDashboard()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  charts.forEach((chart) => chart.dispose())
})
</script>

<style scoped>
.dashboard {
  padding: 4px;
}
.stat-card {
  text-align: center;
}
.stat-label {
  color: #909399;
  font-size: 14px;
}
.stat-value {
  font-size: 26px;
  font-weight: 700;
  margin: 8px 0 4px;
  color: #303133;
}
.stat-extra {
  color: #909399;
  font-size: 12px;
}
.chart {
  width: 100%;
  height: 300px;
}
</style>
