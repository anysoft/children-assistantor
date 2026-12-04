import { labelOrText } from './labels'
import { language } from './language'

const titles: Record<string, string> = {
  OVERVIEW: 'Period overview', GROWTH: 'Height and weight', NUTRITION: 'Nutrition', MEALS: 'Meals',
  SLEEP: 'Sleep', ACTIVITY: 'Activity and outdoor time', SCREEN: 'Screen time', HEALTH: 'Health events',
  MEDICAL: 'Medical visits', MEDICATION: 'Medication records', PREVENTIVE: 'Preventive care',
  VACCINATION: 'Vaccinations', VISION: 'Vision', DENTAL: 'Dental care', DEVELOPMENT: 'Development and milestones',
  BEHAVIOR: 'Behavior and emotions', LEARNING: 'Learning and school', COURSE: 'Classes', PICKUP: 'Pickups',
  ALERTS: 'Recorded alerts', RECOMMENDATION: 'Recorded reminders', TASKS: 'Family tasks',
  TIMELINE: 'Key events', DATA_QUALITY: 'Data sources and coverage',
}

interface Section {
  sectionType?: string
  title?: string
  summaryText?: string
  content?: {
    recordedDays?: number | null
    expectedDays?: number | null
    facts?: { sampleCount?: number }
  }
}

export function sectionTitle(section: Section) {
  return language.value === 'en' ? titles[section.sectionType ?? ''] ?? section.title : section.title
}

export function sectionSummary(section: Section) {
  if (language.value === 'zh') return section.summaryText
  const { recordedDays, expectedDays, facts } = section.content ?? {}
  const coverage = expectedDays == null ? 'Event-based coverage' : `${recordedDays ?? 0}/${expectedDays} days with valid records`
  return facts?.sampleCount == null ? coverage : `Samples: ${facts.sampleCount}. ${coverage}.`
}

const labels: Record<string, string> = {
  日期: 'Date', 记录日期: 'Record date', 测量日期: 'Measurement date', 时区: 'Time zone',
  '身高 cm': 'Height (cm)', '体重 kg': 'Weight (kg)', '周期身高变化 cm': 'Height change (cm)',
  '周期体重变化 kg': 'Weight change (kg)', '周期 BMI 变化': 'BMI change', 测量间隔天数: 'Days between measurements',
  平均总睡眠: 'Average sleep', 平均夜间睡眠: 'Average night sleep', '平均 MVPA': 'Average MVPA',
  平均户外: 'Average outdoor time', 平均屏幕: 'Average screen time', 记录平均值: 'Recorded average', 有效天数: 'Valid days',
  睡眠分钟: 'Sleep (min)', 夜间睡眠分钟: 'Night sleep (min)', 小睡分钟: 'Nap (min)', 活动分钟: 'Activity (min)',
  运动分钟: 'Exercise (min)', 'MVPA 分钟': 'MVPA (min)', 户外分钟: 'Outdoor time (min)', 屏幕分钟: 'Screen time (min)',
  有效日平均摄入: 'Mean intake on valid days', 目标: 'Target', 当天记录完整: 'Daily log complete', 食物记录数: 'Food entries',
  医院: 'Hospital', 科室: 'Department', 就医日期: 'Visit date', 就医原因: 'Reason for visit', 主诉: 'Chief complaint',
  原始就医摘要: 'Recorded visit summary', 记录者提供的诊断原文: 'Recorded diagnosis', 诊断来源: 'Diagnosis source',
  症状: 'Symptom', '体温 ℃': 'Temperature (°C)', 测量时间: 'Measurement time', '最高记录体温 ℃': 'Highest recorded temperature (°C)',
  事项: 'Event', 记录描述: 'Description', 既有规则内容: 'Recorded rule message', 来源: 'Source', 备注: 'Notes',
  观察日期: 'Observation date', 观察状态: 'Observation status', 评估报告名称: 'Assessment report', 原始来源: 'Original source',
  检查日期: 'Exam date', 接种日期: 'Vaccination date', 机构: 'Organization', 名称: 'Name', 单位: 'Unit',
  任务状态: 'Task status', 接送状态: 'Pickup status', 提醒时间: 'Reminder time', 事件时间: 'Event time', 事件摘要: 'Event summary',
}

export function reportLines(lines: string[]) {
  const english = language.value === 'en'
  return lines.map(line => {
    if (english && line === '本周期没有可展示的新记录；未记录不代表数值为零。') return 'No new records to display for this period.'
    return line.split('  ·  ').map(field => {
      const separator = field.indexOf('：')
      if (separator < 0) return english ? labels[field] ?? field : field
      const label = field.slice(0, separator)
      const value = field.slice(separator + 1)
      const formatted = ['单位', '观察状态', '接送状态', '任务状态', '诊断来源'].includes(label) ? labelOrText(value) : value
      if (!english) return label + '：' + formatted
      return labels[label] ? `${labels[label]}: ${value === '未记录' ? 'Not recorded' : formatted}` : field
    }).join('  ·  ')
  })
}
