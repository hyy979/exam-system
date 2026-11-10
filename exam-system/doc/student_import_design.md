# 学生名单批量导入业务逻辑设计文档

## 1. 完整业务流程
批量导入的核心流程如下：
1. **上传文件**：教师在前端选择 Excel 文件（仅限 .xls 格式）并提交。
2. **格式校验**：后端拦截非 .xls 文件，校验文件大小是否符合系统配置。
3. **解析内容**：利用 ExcelUtil（基于 Apache POI）读取文件流。校验第一行表头是否包含「学号、姓名、班级」。
4. **数据清洗与去重**：遍历数据行。
    - 若学号或姓名为空，直接丢弃该行。
    - 使用 HashSet 记录已出现的学号，遇到重复学号直接跳过（去重）。
5. **批量入库**：将清洗后的合法学生列表，通过 StudentDao 批量插入到数据库中，并关联当前 exam_id。
6. **返回统计结果**：向前端返回“导入成功数、忽略重复数、失败数”。

## 2. 异常场景处理规范
| 异常场景 | 校验规则 | 处理方式 |
| :--- | :--- | :--- |
| **文件格式错误** | 后缀名非 .xls 或文件流损坏 | 中断导入，返回提示：“文件格式错误，请上传 Excel 2003 (.xls) 格式文件” |
| **表头不匹配** | 第一行缺少“学号”或“姓名”列 | 中断导入，返回提示：“表头格式错误，必须包含学号、姓名、班级” |
| **重复学号** | Excel 内自身重复，或与数据库已有名单重复 | 忽略该条记录，不报错中断，累加“忽略重复数” |
| **空行/无效数据** | 学号为空、姓名为空 | 忽略该行，不阻断整批导入 |

## 3. 接口设计定义

### 3.1 接口路径
POST /api/exam/{examId}/students/import

### 3.2 入参定义 (Request)
- Content-Type: multipart/form-data
- 参数：
    - examId (Path参数, Integer): 当前考试ID。
    - file (Body参数, File): 要上传的 Excel 文件。

### 3.3 出参定义 (Response)
统一返回 JSON 格式：
```json
{
  "code": 200,
  "message": "导入完成",
  "data": {
    "totalCount": 50,
    "successCount": 45,
    "duplicateCount": 3,
    "invalidCount": 2
  }
}
```

## 4. 依赖与实现
- 工具类依赖：com.henu.exam.util.ExcelUtil
- 数据实体：com.henu.exam.util.StudentRow
- 单元测试：com.henu.exam.util.ExcelUtilTest