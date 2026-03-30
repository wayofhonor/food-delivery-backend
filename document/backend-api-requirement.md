# 昨日菜品售卖数据分析 - 后端接口需求文档

## 1. 接口概述

为前端"昨日菜品售卖分析饼状图"功能提供数据支持，返回昨日各菜品的售卖统计数据。

## 2. 接口详情

### 2.1 获取昨日菜品售卖统计

#### 基本信息

| 项目 | 说明 |
|------|------|
| 接口名称 | 获取昨日菜品售卖统计 |
| 接口地址 | `/admin/report/dishSale/yesterday` |
| 请求方式 | GET |
| 权限要求 | 需要登录，管理员权限 |

#### 请求参数

无需额外参数，后端自动计算昨日日期范围。

#### 响应数据

**响应格式**：JSON

**成功响应示例**：

```json
{
  "code": 1,
  "msg": "成功",
  "data": {
    "dishList": [
      {
        "name": "水煮鱼",
        "value": 156
      },
      {
        "name": "宫保鸡丁",
        "value": 132
      },
      {
        "name": "麻婆豆腐",
        "value": 98
      },
      {
        "name": "红烧肉",
        "value": 87
      },
      {
        "name": "鱼香肉丝",
        "value": 76
      },
      {
        "name": "回锅肉",
        "value": 65
      },
      {
        "name": "酸菜鱼",
        "value": 54
      },
      {
        "name": "糖醋排骨",
        "value": 43
      }
    ],
    "totalCount": 711,
    "dishCount": 8
  }
}
```

**响应字段说明**：

| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 响应码，1-成功，0-失败 |
| msg | String | 响应消息 |
| data | Object | 响应数据 |
| data.dishList | Array | 菜品售卖列表 |
| data.dishList[].name | String | 菜品名称 |
| data.dishList[].value | Integer | 售卖数量（份） |
| data.totalCount | Integer | 昨日菜品总售卖份数 |
| data.dishCount | Integer | 昨日售卖菜品种类数 |

**失败响应示例**：

```json
{
  "code": 0,
  "msg": "获取数据失败",
  "data": null
}
```

## 3. 业务逻辑说明

### 3.1 数据统计规则

1. **时间范围**：昨日 00:00:00 至 23:59:59
2. **统计维度**：按菜品名称分组统计
3. **数据来源**：订单明细表（order_detail）
4. **统计字段**：菜品数量（number字段求和）

### 3.2 数据处理规则

1. **排序规则**：按售卖数量降序排列
2. **数据过滤**：
   - 仅统计已完成订单（status = 5）
   - 排除已取消订单
   - 排除无效数据（number <= 0）
3. **菜品合并**：同名菜品合并统计（如存在不同规格的同名菜品）

### 3.3 SQL 参考

```sql
SELECT 
    d.name AS name,
    SUM(d.number) AS value
FROM 
    order_detail d
JOIN 
    orders o ON d.order_id = o.id
WHERE 
    o.status = 5
    AND o.order_time >= DATE_SUB(CURDATE(), INTERVAL 1 DAY)
    AND o.order_time < CURDATE()
GROUP BY 
    d.name
ORDER BY 
    value DESC;
```

## 4. 异常处理

| 异常情况 | 处理方式 |
|----------|----------|
| 昨日无订单数据 | 返回空列表，totalCount=0，dishCount=0 |
| 数据库查询异常 | 返回 code=0，msg="系统异常" |
| 权限不足 | 返回 code=0，msg="无权限访问" |

## 5. 性能要求

- 接口响应时间：< 500ms
- 支持缓存：建议对昨日数据进行缓存（每日凌晨自动更新）
- 数据量预估：假设昨日订单数约1000单，平均每单3个菜品，数据量可控

## 6. 前端调用示例

### 6.1 API 定义

在 `src/api/index.ts` 中添加：

```typescript
// 获取昨日菜品售卖统计
export function getDishSaleYesterday() {
  return request({
    url: '/admin/report/dishSale/yesterday',
    method: 'get'
  })
}
```

### 6.2 组件调用

```typescript
import { getDishSaleYesterday } from '@/api/index'

async getDishSaleData() {
  try {
    const { data } = await getDishSaleYesterday()
    if (data.code === 1) {
      this.dishSaleData = data.data
    }
  } catch (error) {
    console.error('获取昨日菜品售卖数据失败', error)
  }
}
```

## 7. 测试用例

### 7.1 正常场景

| 测试项 | 预期结果 |
|--------|----------|
| 昨日有订单数据 | 返回正确的菜品售卖列表和统计数据 |
| 昨日无订单数据 | 返回空列表，统计值为0 |
| 多个同名菜品 | 正确合并统计 |

### 7.2 异常场景

| 测试项 | 预期结果 |
|--------|----------|
| 未登录访问 | 返回401未授权 |
| 数据库异常 | 返回code=0，错误提示 |
| 网络超时 | 前端显示加载失败提示 |

## 8. 上线检查清单

- [ ] 接口开发完成
- [ ] 单元测试通过
- [ ] 接口文档更新
- [ ] 性能测试通过
- [ ] 前后端联调完成
- [ ] 测试环境验证通过
- [ ] 生产环境部署完成
