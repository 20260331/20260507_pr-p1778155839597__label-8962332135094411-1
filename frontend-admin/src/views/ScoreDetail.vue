<template>
  <div class="score-detail" v-loading="loading">
    <template v-if="record">
      <!-- Timeout Banner -->
      <div v-if="isTimeout" class="timeout-banner">
        <el-icon size="22"><WarningFilled /></el-icon>
        <div class="banner-body">
          <div class="banner-title">超时自动提交</div>
          <div class="banner-desc">
            考试时间已到，系统已将您当时写下的答案自动保存并提交。
            <strong>已作答的 {{ answeredCount }} 题</strong>已纳入评分，<strong>未作答的 {{ unansweredCount }} 题</strong>按 0 分计。
          </div>
        </div>
      </div>

      <!-- Summary Card -->
      <div class="summary-card" :class="{ 'timeout-card': isTimeout }">
        <div class="summary-left">
          <h2>{{ record.paperTitle }}</h2>
          <div class="summary-info">
            <span>提交时间：{{ formatTime(record.submitTime) }}</span>
            <el-tag v-if="isTimeout" type="danger" effect="dark" size="small">超时自动提交</el-tag>
            <el-tag v-else type="success" effect="dark" size="small">正常提交</el-tag>
          </div>
        </div>
        <div class="summary-right">
          <div class="score-circle" :class="getScoreClass(record.totalScore)">
            <span class="score-value">{{ record.totalScore }}</span>
            <span class="score-label">总分</span>
          </div>
        </div>
      </div>

      <!-- Answer Stats Bar -->
      <div class="stats-bar" :class="{ 'stats-bar-timeout': isTimeout }">
        <div class="stat-item answered">
          <span class="stat-num">{{ answeredCount }}</span>
          <span class="stat-label">已作答</span>
        </div>
        <div class="stat-item unanswered">
          <span class="stat-num">{{ unansweredCount }}</span>
          <span class="stat-label">未作答</span>
        </div>
        <div class="stat-item total">
          <span class="stat-num">{{ record.answers?.length || 0 }}</span>
          <span class="stat-label">总题数</span>
        </div>
        <div v-if="isTimeout" class="stat-hint">
          未作答题按 0 分计入成绩
        </div>
      </div>

      <!-- Questions -->
      <div class="questions-section">
        <div
          v-for="(answer, index) in record.answers"
          :key="answer.id"
          class="question-card"
          :class="{ 'unanswered-card': !answer.userAnswer }"
        >
          <div class="question-header">
            <span class="q-num">第 {{ index + 1 }} 题</span>
            <el-tag :class="getTypeClass(answer.question?.type)" size="small">
              {{ getTypeName(answer.question?.type) }}
            </el-tag>
            <el-tag
              :type="answer.userAnswer ? 'success' : 'info'"
              size="small"
              effect="plain"
            >
              {{ answer.userAnswer ? '已作答' : '未作答' }}
            </el-tag>
            <span class="q-max-score">满分 {{ answer.question?.score }} 分</span>
            <span class="q-score" :class="getAnswerScoreClass(answer)">
              得分：{{ answer.score ?? '-' }}
            </span>
          </div>

          <div class="q-content">{{ answer.question?.content }}</div>

          <div v-if="answer.question?.options" class="q-options">
            <div class="label">选项：</div>
            <div class="options-list">
              <span
                v-for="opt in parseOptions(answer.question.options)"
                :key="opt"
                class="option-item"
                :class="{
                  correct: isCorrectOption(opt, answer.question.answer),
                  selected: isSelectedOption(opt, answer.userAnswer),
                  wrong: isSelectedOption(opt, answer.userAnswer) && !isCorrectOption(opt, answer.question.answer)
                }"
              >
                {{ opt }}
              </span>
            </div>
          </div>

          <div class="answer-compare">
            <div class="answer-item correct-answer">
              <div class="label">
                <el-icon color="#67C23A"><CircleCheck /></el-icon>
                正确答案
              </div>
              <div class="value">{{ answer.question?.answer }}</div>
            </div>
            <div class="answer-item user-answer" :class="{ wrong: answer.userAnswer && answer.score < answer.question?.score, 'no-answer': !answer.userAnswer }">
              <div class="label">
                <el-icon :color="answer.userAnswer ? (answer.score >= answer.question?.score ? '#67C23A' : '#F56C6C') : '#C0C4CC'">
                  <component :is="answer.userAnswer ? (answer.score >= answer.question?.score ? 'CircleCheck' : 'CircleClose') : 'Minus'" />
                </el-icon>
                {{ answer.userAnswer ? '你的答案' : '未作答' }}
              </div>
              <div class="value">{{ answer.userAnswer || '—' }}</div>
            </div>
          </div>

          <div v-if="answer.aiComment" class="ai-comment">
            <el-icon><ChatDotRound /></el-icon>
            <span>{{ answer.aiComment }}</span>
          </div>
        </div>
      </div>

      <!-- Back Button -->
      <div class="action-bar">
        <el-button @click="router.back()">返回</el-button>
        <el-button type="primary" @click="router.push(`/ranking/${record.paperId}`)">
          查看排行榜
        </el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getScoreDetail } from '@/api'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const record = ref(null)

const isTimeout = computed(() => record.value?.status === 'TIMEOUT')
const answeredCount = computed(() => record.value?.answers?.filter(a => a.userAnswer).length || 0)
const unansweredCount = computed(() => record.value?.answers?.filter(a => !a.userAnswer).length || 0)

const typeMap = {
  SINGLE_CHOICE: '单选题',
  MULTI_CHOICE: '多选题',
  TRUE_FALSE: '判断题',
  FILL_BLANK: '填空题',
  SHORT_ANSWER: '简答题',
  ESSAY: '论述题'
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

const getTypeName = (type) => typeMap[type] || type
const getTypeClass = (type) => {
  const map = {
    SINGLE_CHOICE: 'question-type single',
    MULTI_CHOICE: 'question-type multi',
    TRUE_FALSE: 'question-type truefalse',
    FILL_BLANK: 'question-type fill',
    SHORT_ANSWER: 'question-type short',
    ESSAY: 'question-type essay'
  }
  return map[type] || ''
}

const getScoreClass = (score) => {
  if (score >= 90) return 'excellent'
  if (score >= 60) return 'pass'
  return 'fail'
}

const getAnswerScoreClass = (answer) => {
  if (answer.score === null || answer.score === undefined) return ''
  if (answer.score >= answer.question?.score) return 'full'
  if (answer.score > 0) return 'partial'
  return 'zero'
}

const parseOptions = (options) => {
  try {
    return JSON.parse(options)
  } catch {
    return []
  }
}

const isCorrectOption = (opt, answer) => {
  const letter = opt.charAt(0)
  return answer?.includes(letter)
}

const isSelectedOption = (opt, userAnswer) => {
  const letter = opt.charAt(0)
  return userAnswer?.includes(letter)
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getScoreDetail(route.params.recordId)
    record.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style lang="scss" scoped>
.score-detail {
  .timeout-banner {
    background: #FEF0F0;
    border: 1px solid #FBC4C4;
    border-left: 4px solid #F56C6C;
    border-radius: 8px;
    padding: 20px 24px;
    display: flex;
    align-items: flex-start;
    gap: 14px;
    margin-bottom: 20px;
    color: #F56C6C;

    .el-icon {
      margin-top: 2px;
      flex-shrink: 0;
    }

    .banner-body {
      display: flex;
      flex-direction: column;
      gap: 6px;

      .banner-title {
        font-size: 17px;
        font-weight: 700;
        color: #F56C6C;
      }

      .banner-desc {
        font-size: 14px;
        color: #606266;
        line-height: 1.8;

        strong {
          color: #F56C6C;
        }
      }
    }
  }

  .summary-card {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border-radius: 12px;
    padding: 32px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    color: #fff;

    &.timeout-card {
      background: linear-gradient(135deg, #f56c6c 0%, #e6475b 100%);
    }

    h2 {
      font-size: 24px;
      margin-bottom: 12px;
    }

    .summary-info {
      opacity: 0.95;
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .score-circle {
      width: 100px;
      height: 100px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.2);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;

      .score-value {
        font-size: 32px;
        font-weight: 700;
      }

      .score-label {
        font-size: 12px;
        opacity: 0.8;
      }

      &.excellent { background: rgba(103, 194, 58, 0.3); }
      &.fail { background: rgba(245, 108, 108, 0.3); }
    }
  }

  .stats-bar {
    background: #fff;
    border-radius: 8px;
    padding: 16px 24px;
    display: flex;
    align-items: center;
    gap: 32px;
    margin-bottom: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

    &.stats-bar-timeout {
      border: 1px solid #FBC4C4;
    }

    .stat-item {
      display: flex;
      align-items: baseline;
      gap: 6px;

      .stat-num {
        font-size: 24px;
        font-weight: 700;
      }

      .stat-label {
        font-size: 13px;
        color: #909399;
      }

      &.answered .stat-num { color: #67C23A; }
      &.unanswered .stat-num { color: #909399; }
      &.total .stat-num { color: #409EFF; }
    }

    .stat-hint {
      margin-left: auto;
      font-size: 13px;
      color: #F56C6C;
      font-weight: 500;
    }
  }

  .question-card {
    background: #fff;
    border-radius: 8px;
    padding: 24px;
    margin-bottom: 16px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    border-left: 4px solid #409EFF;

    &.unanswered-card {
      border-left-color: #C0C4CC;
      background: #FAFAFA;
    }

    .question-header {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 16px;
      padding-bottom: 12px;
      border-bottom: 1px solid #EBEEF5;

      .q-num {
        font-weight: 600;
      }

      .q-max-score {
        color: #909399;
        font-size: 12px;
      }

      .q-score {
        margin-left: auto;
        font-weight: 600;

        &.full { color: #67C23A; }
        &.partial { color: #E6A23C; }
        &.zero { color: #F56C6C; }
      }
    }

    .q-content {
      font-size: 15px;
      line-height: 1.8;
      margin-bottom: 16px;
    }

    .q-options {
      margin-bottom: 16px;

      .label {
        color: #909399;
        font-size: 12px;
        margin-bottom: 8px;
      }

      .options-list {
        display: flex;
        flex-direction: column;
        gap: 8px;
      }

      .option-item {
        padding: 8px 12px;
        background: #F5F7FA;
        border-radius: 4px;
        font-size: 14px;

        &.correct {
          background: #E1F3D8;
          color: #67C23A;
        }

        &.selected {
          border: 2px solid #409EFF;
        }

        &.wrong {
          background: #FEF0F0;
          color: #F56C6C;
          border-color: #F56C6C;
        }
      }
    }

    .answer-compare {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 16px;
      margin-bottom: 16px;

      .answer-item {
        padding: 12px;
        border-radius: 8px;
        background: #F5F7FA;

        .label {
          display: flex;
          align-items: center;
          gap: 6px;
          font-size: 12px;
          color: #909399;
          margin-bottom: 8px;
        }

        .value {
          font-size: 14px;
          line-height: 1.6;
        }

        &.correct-answer {
          background: #F0F9EB;
        }

        &.wrong {
          background: #FEF0F0;
        }

        &.no-answer {
          background: #F5F7FA;
          border: 1px dashed #DCDFE6;

          .value {
            color: #C0C4CC;
            font-style: italic;
          }
        }
      }
    }

    .ai-comment {
      display: flex;
      align-items: flex-start;
      gap: 8px;
      padding: 12px;
      background: #FDF6EC;
      border-radius: 8px;
      color: #E6A23C;
      font-size: 13px;
      line-height: 1.6;
    }
  }

  .action-bar {
    display: flex;
    justify-content: center;
    gap: 16px;
    margin-top: 24px;
  }
}
</style>
