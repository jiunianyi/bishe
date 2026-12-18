# 校园宿舍管理系统 前后端接口契约（API 规范）

> 本文档是后端 dorm-server 与前端 dorm-web 的**唯一统一契约**，两端必须严格按此实现，字段名大小写必须一致。
> 后端所有接口统一前缀 `/api`。除登录外，所有请求必须携带请求头 `Authorization: Bearer <token>`（也可兼容 `token: <token>`）。

## 0. 全局约定

### 0.1 响应结构
所有接口返回 JSON，结构统一：

```json
{ "code": 200, "msg": "操作成功", "data": ... }
```

- `code`: 200 成功；401 未登录/token过期；403 无权限；400 参数错误；500 业务失败/服务器错误
- 分页接口 `data` 结构：`{ "list": [...], "total": 123 }`
- 前端 axios 拦截器：code===401 时清空 token 跳转登录页；code!==200 时 `Message.error(msg)`

### 0.2 角色编号（roleId）
| roleId | 角色 | 登录账号(种子) |
|---|---|---|
| 1 | 学生 | stu20210101 等 |
| 2 | 宿管 | suguan(1号楼) / suguan2(2号楼) / suguan3(3号楼) |
| 3 | 辅导员 | fudaoyuan |
| 4 | 维修人员 | weixiu |
| 5 | 管理员 | admin |

所有种子账号密码均为 `123456`。

### 0.3 枚举值
- **工单状态 status**：`0待审核 1待派单 2维修中 3待验收 4已完成 5已驳回`
- **故障类型 faultType**：`水电故障 / 门窗故障 / 家具设施 / 网络故障 / 其他`
- **异常类型 type**：`安全隐患 / 违纪行为 / 设施异常 / 其他`
- **异常状态 status**：`0未处理 1已处理`
- **住宿申请 type**：`1调宿 2退宿`；**status**：`0待审核 1通过 2驳回`
- **通知范围 targetRole**：`ALL / 1 / 2 / 3 / 4 / 5`
- **性别 gender**：`1男 2女`；**用户/学生 status**：`0禁用 1正常`

### 0.4 菜单授权与数据范围

除登录、本人信息和本人密码外，每个业务请求都要通过菜单权限检查。下文中的角色说明表示业务身份和数据范围，实际使用还需持有对应菜单键。第 13 节列出共享接口的授权规则。
- **学生(1)**：报修/异常/申请只能操作本人数据；卫生记录只能看本人宿舍
- **辅导员(3)**：只能看 `sys_user.class_scope`（逗号分隔班级名）内班级学生的数据（班级住宿/报修/卫生/异常）
- **维修人员(4)**：只能看 `repair_user_id = 自己` 的工单
- **宿管(2)**：仅管辖**自己绑定的一栋楼**（`sys_user.building_id`），只能查看/操作本楼栋的宿舍、学生、报修、卫生、统计等数据；**管理员(5)**：全部数据 + 用户/角色管理
- 未登录访问受保护接口 → 401；未获授权 → 403（响应体 code）

### 0.5 学生报修时的宿舍确定
学生提交报修时，宿舍取该学生当前 `student_info.room_id`；未入住则报错"未入住宿舍"。

---

## 1. 认证模块 AuthController

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | /api/auth/login | 登录 | 公开 |
| GET | /api/auth/info | 当前用户信息 | 登录即可 |
| PUT | /api/auth/password | 修改密码 | 登录即可 |

**POST /api/auth/login** 请求：
```json
{ "username": "suguan", "password": "123456" }
```
响应 data：
```json
{
  "token": "xxx",
  "user": { "userId": 2, "username": "suguan", "realName": "王阿姨", "roleId": 2, "roleName": "宿管", "permissions": ["dashboard", "dorm:room"] }
}
```
（密码为 MD5 比对；账号禁用或密码错误返回 code 500，msg 说明原因）

**GET /api/auth/info** 响应 data 同上 `user` 对象（附加 `phone`、`classScope`、`buildingId` 字段，宿管带自己的楼栋ID）。

**PUT /api/auth/password** 请求 `{ "oldPassword": "123456", "newPassword": "1234567" }`，成功 `data: null`。

---

## 2. 用户管理 UserController（账号维护需要 system:user，派单、班级重置密码使用各自菜单）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/users | 分页查询：pageNum, pageSize, username(模糊), realName(模糊), roleId, className（学生所属班级精确匹配，返回 className） |
| POST | /api/users | 新增：username, password, realName, roleId, phone, classScope(仅辅导员填), buildingId(宿管必填), status |
| PUT | /api/users/{id} | 编辑：realName, roleId, phone, classScope, buildingId, status（不能改 username/password） |
| DELETE | /api/users/{id} | 删除（禁止删除自己；被工单/记录引用的用户禁止删除，报"该用户存在业务数据"） |
| PUT | /api/users/{id}/reset-password | 重置密码为 123456 |
| GET | /api/users/repairmen | 维修人员下拉列表（roleId=4 且 status=1），供派单使用，宿管/管理员可用 |
| PUT | /api/users/reset-student-password/{studentId} | **辅导员专用**：按学生ID重置该学生登录账号密码为 123456（校验学生班级在辅导员 class_scope 内、且已开通账号，否则报错） |

用户列表 data.list 每项字段：`userId, username, realName, roleId, roleName, phone, classScope, buildingId, buildingName(可空), status, createTime`。
新增/编辑校验：roleId=2(宿管) 时 buildingId 必填且必须存在；roleId≠2 时忽略 buildingId。

---

## 3. 角色管理 RoleController（管理员专用）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/roles | 角色列表（全部字段） |
| PUT | /api/roles/{id} | 编辑：roleName, perms(逗号分隔菜单键), remark |

字段：`roleId, roleName, roleKey, perms, remark`。内置角色(roleId<=5)不允许删除、不允许改 roleKey。
角色列表另外返回 `assignableMenus`（可分配的菜单键数组）和 `permissions`（实际生效的菜单键数组）。树按前者生成，按后者勾选。保存时将选中的叶子键以英文逗号连接为 `perms`，不提交父节点。空字符串清空权限，省略此字段保留原值。管理员必须保留 `system:role`。历史数据中的管理员 ALL 会展开为该身份可用的全部菜单，其他旧父节点不会授予权限。

---

## 4. 楼栋管理 BuildingController（管理员/宿管）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/buildings | 楼栋列表（含房间数 roomCount），可按 buildingName 模糊查询；**宿管只返回自己负责的楼栋** |
| GET | /api/buildings/options | 仅返回楼栋 ID 和名称，供用户管理与宿舍管理下拉框使用 |
| POST | /api/buildings | 新增：buildingName, buildingCode(唯一), floorCount, remark |
| PUT | /api/buildings/{id} | 编辑同上 |
| DELETE | /api/buildings/{id} | 删除（楼下有房间则报错"该楼栋下存在宿舍，无法删除"） |

列表项字段：`buildingId, buildingName, buildingCode, floorCount, roomCount, remark, createTime`。

---

## 5. 宿舍管理 RoomController（管理员/宿管）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/rooms | 分页：pageNum, pageSize, buildingId, roomNo(模糊), floor；每项含 buildingName, usedBeds；宿管强制限定本楼栋 |
| GET | /api/rooms/all | 全部宿舍（下拉用，按 buildingId 过滤可选参数），返回 id/roomNo/buildingId/buildingName/bedCount/usedBeds/fullRoomNo；宿管强制限定本楼栋 |
| GET | /api/rooms/available | 调宿申请可选的空余宿舍 |
| POST | /api/rooms | 新增：buildingId, roomNo, floor, bedCount, remark（同楼栋房号唯一；宿管只能在本楼栋下新增） |
| PUT | /api/rooms/{id} | 编辑：roomNo, floor, bedCount, remark（bedCount 不能小于 usedBeds；宿管只能编辑本楼栋宿舍） |
| DELETE | /api/rooms/{id} | 删除（有学生入住则报错；宿管只能删除本楼栋宿舍） |

`usedBeds` 由学生入住关系实时统计（SQL 子查询 COUNT）。`fullRoomNo` = 楼栋名+房号，如 "1号楼101"。

---

## 6. 学生信息 StudentController

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | /api/students | 分页：pageNum, pageSize, name(模糊), studentNo, className, buildingId, roomId, onlyNoRoom(true=只看未入住) | 管理员(全部)；宿管(仅本楼栋已入住学生)；辅导员(自动限定 class_scope 内班级) |
| GET | /api/students/checkin-candidates | 仅未入住学生，分页 | 入住登记 |
| GET | /api/students/checkout-candidates | 仅已入住学生，分页 | 退宿办理 |
| GET | /api/students/classes | 返回学生档案及辅导员管辖范围中的班级名，去重排序 | 管理员/宿管 |
| POST | /api/students | studentNo(唯一), name, gender, className。管理员新增时同步开通账号，账号为学号，初始密码 123456，开户失败则回滚。宿管仍可手动开户 | 管理员/宿管 |
| PUT | /api/students/{id} | 编辑：name, gender, className | 管理员/宿管 |
| DELETE | /api/students/{id} | 删除（已入住或存在业务数据则报错） | 管理员 |
| POST | /api/students/{id}/open-account | 为学生开通登录账号（创建 sys_user：username=studentNo, 密码123456, roleId=1，回填 student_info.user_id；已有账号则报"已开通"） | 管理员/宿管 |

列表项字段：`studentId, studentNo, name, gender, className, roomId, roomNo(可空), buildingName(可空), userId, checkinTime, status, createTime`。

---

## 7. 住宿管理 StayController

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | /api/stay/my | 我的住宿信息（student_info + room + building + 本人宿舍全部室友列表） | 学生(仅本人)；辅导员(限本班)/管理员(全部)/宿管(限本楼栋) 传 studentId 参数可查指定学生 |
| GET | /api/stay/repair-room | 返回本人的房间信息，不含室友与学生档案 | 我的报修 |
| GET | /api/stay/my-applies | 我的住宿申请列表（含 targetRoomNo/buildingName） | 学生(本人) |
| POST | /api/stay/apply | 提交申请：type(1调宿/2退宿), targetRoomId(调宿必填), reason；调宿目标房间须有空床，退宿须已入住 | 学生 |
| GET | /api/stay/applies | 待审核申请分页：pageNum, pageSize, type, status | 管理员(全部)/宿管(仅本楼栋学生申请) |
| PUT | /api/stay/applies/{id}/audit | 审核：status(1通过/2驳回), auditRemark；通过调宿=把学生 room_id 改到目标宿舍并更新两房 used_beds；通过退宿=清空 room_id/checkin_time；记录 audit_time | 管理员(全部)/宿管(限本楼栋) |
| POST | /api/stay/checkin | 入住登记：studentId, roomId（校验房间空床、学生未入住；写入 room_id/checkin_time，房间 used_beds+1） | 管理员(任意楼栋)/宿管(仅本楼栋宿舍) |
| POST | /api/stay/checkout | 退宿办理：studentId（校验已入住；清空 room_id/checkin_time，used_beds-1） | 管理员(任意)/宿管(仅本楼栋学生) |

`/api/stay/my` data：`{ "student": {...}, "room": {"roomId","roomNo","buildingId","buildingName","bedCount","usedBeds","floor"}, "roommates": [ {name, studentNo, className} ] }`。

---

## 8. 报修工单 RepairController（核心状态机）

状态流转：
```
0待审核 --通过--> 1待派单 --派单--> 2维修中 --提交完成--> 3待验收 --学生验收--> 4已完成
   └────驳回────► 5已驳回
```

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | /api/repairs | 学生提交报修：faultType, description, image(可选)。宿舍取本人当前宿舍，自动生成 order_no=`RO+yyyyMMddHHmmss+3位随机`，status=0，写日志"提交报修" | 学生 |
| GET | /api/repairs/my | 我的工单分页：pageNum, pageSize, status(可选) | 学生 |
| GET | /api/repairs | 全部工单分页：pageNum, pageSize, status, faultType, roomNo(模糊), orderNo | 管理员(全部)；宿管(仅本楼栋宿舍工单)；辅导员(本班学生工单) |
| GET | /api/repairs/worker | 派给我的工单分页：pageNum, pageSize, status | 维修人员 |
| GET | /api/repairs/{id} | 工单详情：工单 + 宿舍/楼栋 + 报修人/维修人姓名 + 日志列表 | 相关人员(本人/宿管/管理员/对应辅导员/对应维修工) |
| PUT | /api/repairs/{id}/audit | 审核：pass(true/false), remark；true: 0→1 写日志"审核通过"；false: 0→5 写日志"审核驳回"；记 audit_time | 管理员(全部)/宿管(仅本楼栋工单) |
| PUT | /api/repairs/{id}/assign | 派单：repairUserId(维修人员)；1→2，记 assign_time，写日志"派单" | 管理员(全部)/宿管(仅本楼栋工单) |
| PUT | /api/repairs/{id}/start | 开始维修：2→2(仅记日志"开始维修"，状态不变) | 本人维修工 |
| PUT | /api/repairs/{id}/finish | 提交完成：repairResult(必填), material；2→3，记 finish_time，写日志"维修完成" | 本人维修工 |
| PUT | /api/repairs/{id}/accept | 学生验收：3→4，记 accept_time，写日志"验收通过" | 报修人本人 |
| GET | /api/repairs/{id}/logs | 工单操作日志（时间正序） | 相关人员 |

列表项字段：`orderId, orderNo, roomId, roomNo, buildingName, faultType, description, image, status, statusText, reporterName, repairUserName, createTime, auditTime, assignTime, finishTime, acceptTime`。详情附加：`auditRemark, repairResult, material`。
日志项字段：`logId, orderId, operatorName, action, remark, createTime`。

---

## 9. 卫生检查 HealthController

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | /api/healths | 录入：roomId, score(0-100,可小数), remark, checkTime(默认当前时间) | 管理员(任意)/宿管(仅本楼栋宿舍) |
| GET | /api/healths | 分页：pageNum, pageSize, buildingId, roomId, startDate, endDate(格式yyyy-MM-dd) | 学生(本人宿舍)；辅导员(本班宿舍)；宿管(本楼栋)/管理员(全部) |
| GET | /api/healths/stats | 统计：可选 buildingId, startDate, endDate；返回：{ totalCount, avgScore, excellentCount(>=90), badCount(<60), buildingStats:[{buildingId,buildingName,avgScore,excellentCount,badCount}], trend:[{month:'2026-07',avgScore}] } | 宿管(本楼栋)/管理员(全部)/辅导员(本班范围) |

列表项字段：`recordId, roomId, roomNo, buildingId, buildingName, score, remark, checkerName, checkTime`。

---

## 10. 通知公告 NoticeController

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | /api/notices | 分页：pageNum, pageSize，可选 keyword（标题或正文包含关键词）、excludeId（排除指定公告）。只返回 targetRole=ALL 或 =当前用户 roleId 的通知，按时间倒序 | 通知公告 |
| GET | /api/notices/{id} | 详情 | 授权通知公告的目标受众、发布人或管理员 |
| GET | /api/notices/published | 本人已发布的公告，管理员可看全部已发布公告 | 发布公告 |
| POST | /api/notices | 发布：title, content, targetRole(ALL/1/2/3/4/5) | 发布公告 |
| DELETE | /api/notices/{id} | 删除（仅发布人本人或管理员） | 发布公告 |

列表项字段：`noticeId, title, content, publisherName, targetRole, targetRoleText, createTime`。

---

## 11. 数据统计 StatsController（管理员全校汇总；宿管限本楼栋；辅导员限本班范围）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/stats/overview | 总览：{ buildingCount, roomCount, studentCount, occupiedCount, repairTotal, repairPending(0+1状态数), healthAvg, noticeCount } |
| GET | /api/stats/occupancy | 楼栋入住率：[{ buildingName, bedCount, usedBeds, rate }] |
| GET | /api/stats/class-distribution | 班级住宿分布：[{ className, count }] |
| GET | /api/stats/repair-type | 报修类型占比：[{ name, value }]（value=工单数） |
| GET | /api/stats/repair-status | 工单状态分布：[{ name, value }]（name 用中文状态名） |
| GET | /api/stats/repair-efficiency | { repairTotal, completedCount, finishRate(百分比数字), avgHandleHours(平均处理小时,保留1位) }（处理时长=create_time 到 accept_time） |
| GET | /api/stats/health-trend | 近6个月评分趋势：[{ month:'2026-07', avgScore }]（按 check_time 的 DATE_FORMAT '%Y-%m' 分组） |

辅导员调用时以上接口数据范围自动限定为本班学生相关（住宿/报修/卫生）。

---

## 12. 文件上传 UploadController

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/upload/image | multipart 表单，字段名 `file`；限制 5MB、jpg/png/gif/webp；保存到 `{工作目录}/uploads/` 下按日期分子目录，文件名含上传者 ID 和 UUID。返回的 data.url 用作提交工单的图片标识，需由上传者本人提交 |
| GET | /api/repairs/{id}/image | 携带令牌按工单 ID 读取图片。成功返回图片二进制，失败返回 JSON。旧 /uploads/ 地址不再公开提供文件 |


---

## 13. 动态菜单与接口授权

登录与 `GET /api/auth/info` 返回当前用户的 `permissions` 数组。每次业务请求都以数据库中的用户角色、楼栋、班级和角色授权为准。菜单键与前端路径一一对应，例如 `repair:manage` 对应 `/repair/manage`。后端在 `Menu.java` 中列出各身份可分配范围，业务接口使用 `@RequireMenu`，未配置的业务接口默认拒绝。

| 菜单键 | 允许的操作 |
|---|---|
| dashboard | 首页。统计图表另需 stats，最近工单另需 repair:worker |
| system:user / system:role | 账号维护 / 角色授权。管理员的角色管理固定保留 |
| dorm:building / dorm:room / dorm:student | 分别维护楼栋、宿舍、学生。删除学生仅管理员可用 |
| stay:my / stay:apply | 本人住宿与退宿申请 / 调宿申请。提交按 type 校验，历史仅返回授权类型 |
| stay:checkin / stay:checkout / stay:audit | 入住登记 / 退宿办理 / 住宿申请审核 |
| stay:class | 管辖班级的学生列表、住宿明细和学生密码重置 |
| repair:my / repair:manage | 本人报修、上传与验收 / 工单审核、维修人员选项与派单 |
| repair:worker / repair:list | 处理分配给本人的工单 / 管辖班级工单。详情、图片与日志还要校验工单归属 |
| health:check / health:list | 卫生录入 / 卫生历史及汇总。学生只能看本人宿舍记录 |
| notice:list / notice:publish | 查看公告 / 发布与管理已发布公告，可单独分配 |
| stats | 统计接口，受负责楼栋或管辖班级限制 |

宿舍选项 `/rooms/all` 供宿舍管理、入住登记、卫生录入或非学生卫生记录使用。辅导员只能看到管辖班级涉及的房间。班级选项 `/students/classes` 供学生管理和用户管理使用。

学生优先进入已授权的公告页。其他用户优先进入首页。首选页未获授权时，进入首个可用菜单。没有菜单时进入 `/no-access`，可以刷新权限、修改本人密码或退出。前端在导航、页面重新可见、窗口聚焦及收到 403 时重新获取权限，可见页面还会每 15 秒同步。后端从保存后的下一次请求起执行新授权。

## 14. 前后端联调地址约定

- 后端：http://localhost:8080（/api）
- 前端 dev：http://localhost:8081，开发服务器将 `/api` 代理到 http://localhost:8080
- 生产：`npm run build` 产出 dist/ 可拷贝到后端 static/ 目录由 SpringBoot 托管

## 房态、床位、消息和 Excel

以下路径相对于 /api，沿用 Bearer 登录及现有菜单授权。

| 方法与路径 | 菜单和范围 | 说明 |
| --- | --- | --- |
| GET /rooms/all | 原有房间选择权限 | 增加 floor。仅 stay:checkin 返回 beds，含 studentId、studentNo、name、bedNo、bedConfirmed，宿管限本楼 |
| POST /stay/checkin | stay:checkin | 增加可选 bedNo，省略时分配最小可用床号 |
| PUT /stay/bed | stay:checkin | 提交 roomId、studentId、oldBedNo、bedNo。目标已有人时须附 targetStudentId，原地确认填自己，互换填对方，空床不填。数据变化时拒绝 |
| PUT /stay/applies/{id}/audit | stay:audit | 通过调宿时自动选床或指定 bedNo。跨楼申请仅管理员处理 |
| GET /messages | 各来源业务菜单的并集 | 公告、住宿审批、报修当前状态，按时间倒序，最多 100 条。工单和公告各取最近 50 条，待审住宿最多 50 条 |
| POST /messages/read | 同上 | JSON 字符串数组，仅可提交当前账号可见消息的 key |
| GET /students/excel/template | 管理员且有 dorm:student | 下载 xlsx 模板 |
| POST /students/excel/import | 管理员且有 dorm:student | multipart/form-data 的 file 字段，成功返回新增人数 |
| GET /students/excel/export | dorm:student 或 stay:class | 支持 name、studentNo、className、buildingId、roomId、onlyNoRoom 和 keyword。宿管仅本楼已入住学生，辅导员仅所管班级 |

student_info.bed_no 为宿舍内从 1 开始的床号，未入住为 NULL。bed_confirmed 为 1 表示已确认，0 表示待核实或未入住。message_read 以 user_id 和 event_key 为联合主键，read_time 为首次标记已读时间。
