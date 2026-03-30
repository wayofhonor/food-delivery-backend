# 昨日菜品售卖数据分析饼状图 - 前端需求文档

## 1. 功能概述

在数据统计页面（`/statistics`）中，当用户点击"昨日"导航标签时，在页面底部新增一个菜品售卖数据分析饼状图模块，展示昨日菜品售卖情况。

## 2. 功能位置

- **页面路径**：`/statistics`
- **触发条件**：点击顶部导航栏的"昨日"标签（`tabsParam[0]`）
- **显示位置**：在现有"销量排名TOP10"模块下方

## 3. 功能需求详情

### 3.1 展示内容

1. **饼状图**：
   - 使用 ECharts 饼状图（pie chart）展示
   - 展示昨日各菜品的售卖数量占比
   - 每个扇区显示：菜品名称 + 售卖数量
   - 鼠标悬停时显示详细信息（菜品名称、售卖数量、占比百分比）

2. **统计数据卡片**：
   - 昨日菜品总售卖份数
   - 昨日售卖菜品种类数

### 3.2 交互行为

1. **显示/隐藏逻辑**：
   - 默认不显示该模块
   - 仅当点击"昨日"标签时显示
   - 切换到其他标签时隐藏

2. **饼状图交互**：
   - 支持鼠标悬停高亮
   - 支持点击图例切换显示/隐藏
   - 支持鼠标滚轮缩放（可选）

### 3.3 UI设计要求

- 模块标题：**昨日菜品售卖分析**
- 卡片样式与现有统计卡片保持一致
- 饼状图配色使用主题色系（建议使用渐变色系）
- 响应式布局，适配不同屏幕尺寸

## 4. 技术实现方案

### 4.1 组件结构

```
src/views/statistics/
├── index.vue                    # 主页面（需修改）
└── components/
    └── dishSalePie.vue          # 新增：昨日菜品售卖饼状图组件
```

### 4.2 组件设计

#### 4.2.1 dishSalePie.vue 组件

**Props**：
| 参数 | 说明 | 类型 | 必填 |
|------|------|------|------|
| dishData | 菜品售卖数据 | Object | 是 |

**数据结构**：
```typescript
interface DishSaleData {
  dishList: Array<{
    name: string;      // 菜品名称
    value: number;     // 售卖数量
  }>;
  totalCount: number;  // 总售卖份数
  dishCount: number;   // 售卖菜品种类数
}
```

#### 4.2.2 ECharts 配置

```javascript
{
  title: {
    text: '昨日菜品售卖分析',
    left: 'center'
  },
  tooltip: {
    trigger: 'item',
    formatter: '{b}: {c}份 ({d}%)'
  },
  legend: {
    orient: 'vertical',
    left: 'left',
    top: 'middle'
  },
  series: [
    {
      name: '菜品售卖',
      type: 'pie',
      radius: ['40%', '70%'],
      avoidLabelOverlap: false,
      itemStyle: {
        borderRadius: 10,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: {
        show: true,
        formatter: '{b}: {c}份'
      },
      emphasis: {
        label: {
          show: true,
          fontSize: 16,
          fontWeight: 'bold'
        }
      },
      data: [] // 从接口获取
    }
  ]
}
```

### 4.3 主页面修改

在 `statistics/index.vue` 中：

1. 引入新组件 `dishSalePie.vue`
2. 添加 `showDishPie` 状态变量，控制组件显示
3. 在 `getTitleNum` 方法中判断是否为"昨日"（index === 0）
4. 调用接口获取昨日菜品售卖数据

```vue
<template>
  <div class="dashboard-container home">
    <!-- 现有内容... -->
    
    <!-- 新增：昨日菜品售卖分析 -->
    <DishSalePie 
      v-if="showDishPie && dishSaleData.dishList.length > 0" 
      :dish-data="dishSaleData" 
    />
  </div>
</template>
```

## 5. 数据流

```
用户点击"昨日"标签
    ↓
触发 toggleTabs(0)
    ↓
emit('sendTitleInd', 1)
    ↓
父组件 getTitleNum(1)
    ↓
设置 showDishPie = true
    ↓
调用 getDishSaleData() 接口
    ↓
渲染饼状图组件
```

## 6. 样式规范

- 模块容器：白色背景，圆角8px，阴影效果
- 标题：18px，加粗，颜色 #333
- 统计卡片：与现有卡片风格一致
- 饼状图：宽度自适应，最小高度300px

## 7. 兼容性要求

- 支持主流浏览器（Chrome、Firefox、Safari、Edge）
- 响应式适配：支持1366px及以上分辨率

## 8. 验收标准

1. 点击"昨日"标签后，饼状图正确显示
2. 切换到其他标签时，饼状图正确隐藏
3. 饼状图数据与实际售卖数据一致
4. 统计卡片数据正确显示
5. 鼠标交互正常（悬停、点击图例）
6. 页面布局不冲突，不影响现有功能
