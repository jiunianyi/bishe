# 校园宿舍管理系统 后端接口联调测试脚本
# 用法: powershell -NoProfile -ExecutionPolicy Bypass -File D:\bishe\scripts\test-api.ps1
# 前置: 后端已在 http://localhost:8080 启动, 数据库已初始化

param([string]$Base = 'http://localhost:8080')
$ErrorActionPreference = 'Continue'
$Pass = 0
$Fail = 0
$FailList = @()

function Invoke-Api {
    param([string]$Method, [string]$Path, $Body, [string]$Token)
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    try {
        $params = @{ Method = $Method; Uri = "$Base$Path"; Headers = $headers; TimeoutSec = 15 }
        if ($null -ne $Body) {
            # PowerShell 5.1 字符串 body 按 Latin-1 编码发送导致中文乱码, 改为 UTF-8 字节发送
            $json = $Body | ConvertTo-Json -Depth 6 -Compress
            $params['ContentType'] = 'application/json; charset=utf-8'
            $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
        }
        $resp = Invoke-RestMethod @params
        return $resp
    } catch {
        if ($_.Exception.Response) {
            $sr = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
            try { return ($sr.ReadToEnd() | ConvertFrom-Json) } catch { return $null }
        }
        return $null
    }
}

function Check {
    param([string]$Name, $Cond, [string]$Extra = '')
    if ($Cond) { $script:Pass++; Write-Host "[PASS] $Name" -ForegroundColor Green }
    else { $script:Fail++; $script:FailList += "$Name $Extra"; Write-Host "[FAIL] $Name  $Extra" -ForegroundColor Red }
}

Write-Host '==== 1. 登录认证 ===='
$login = @{}
foreach ($acc in @('admin','suguan','suguan2','suguan3','fudaoyuan','weixiu','stu20210101')) {
    $r = Invoke-Api POST '/api/auth/login' @{ username = $acc; password = '123456' }
    Check "登录 $acc" ($r -and $r.code -eq 200 -and $r.data.token)
    $login[$acc] = $r
}
$tAdmin = $login['admin'].data.token
$tSuguan = $login['suguan'].data.token
$tSuguan2 = $login['suguan2'].data.token
$tFu = $login['fudaoyuan'].data.token
$tWx = $login['weixiu'].data.token
$tStu = $login['stu20210101'].data.token

Check '错误密码被拒绝' ((Invoke-Api POST '/api/auth/login' @{username='suguan';password='wrong'}).code -ne 200)
Check '无token访问被拦截401' ((Invoke-Api GET '/api/auth/info').code -eq 401)
Check '宿管登录返回楼栋ID=1' ($login['suguan'].data.user.buildingId -eq 1)
Check '宿管2登录返回楼栋ID=2' ($login['suguan2'].data.user.buildingId -eq 2)

Write-Host '==== 2. 学生业务闭环 ===='
$r = Invoke-Api GET '/api/stay/my' $null $tStu
Check '学生查我的住宿' ($r.code -eq 200 -and $r.data.room -and $r.data.room.roomNo -eq '101')
$r = Invoke-Api GET '/api/repairs/my?pageNum=1&pageSize=10' $null $tStu
Check '学生查我的工单' ($r.code -eq 200 -and $r.data.list.Count -ge 1)
$r = Invoke-Api POST '/api/repairs' @{ faultType = '水电故障'; description = '联调测试报修-水龙头滴水'; image = '' } $tStu
Check '学生提交报修' ($r.code -eq 200 -and $r.data -and $r.data.orderId)
$newOrderId = $r.data.orderId
$r = Invoke-Api GET '/api/healths?pageNum=1&pageSize=10' $null $tStu
Check '学生查卫生记录(仅本人宿舍)' ($r.code -eq 200)
$r = Invoke-Api GET '/api/notices?pageNum=1&pageSize=10' $null $tStu
Check '学生查通知公告' ($r.code -eq 200)
$r = Invoke-Api POST '/api/stay/apply' @{ type = 1; targetRoomId = 3; reason = '联调测试-作息冲突申请调宿' } $tStu
Check '学生调宿申请(103有空床)' ($r.code -eq 200)

Write-Host '==== 3. 宿管审核派单闭环 ===='
$r = Invoke-Api GET '/api/repairs?pageNum=1&pageSize=50&status=0' $null $tSuguan
Check '宿管查待审核工单' ($r.code -eq 200)
$pendingId = $null
if ($r.code -eq 200) {
    $target = $r.data.list | Where-Object { $_.orderId -eq $newOrderId } | Select-Object -First 1
    if ($target) { $pendingId = $target.orderId }
}
if ($pendingId) {
    $r = Invoke-Api PUT "/api/repairs/$pendingId/audit" @{ pass = $true; remark = '联调审核通过' } $tSuguan
    Check '宿管审核通过(0->1)' ($r.code -eq 200)
    $r = Invoke-Api PUT "/api/repairs/$pendingId/assign" @{ repairUserId = 4 } $tSuguan
    Check '宿管派单给维修(1->2)' ($r.code -eq 200)
} else {
    Check '找到新提交的待审核工单' $false
}

Write-Host '==== 4. 维修工闭环 ===='
$r = Invoke-Api GET '/api/repairs/worker?pageNum=1&pageSize=50' $null $tWx
Check '维修查派给我的工单' ($r.code -eq 200)
if ($pendingId -and $r.code -eq 200) {
    $mine = $r.data.list | Where-Object { $_.orderId -eq $pendingId } | Select-Object -First 1
    if ($mine) {
        $r = Invoke-Api PUT "/api/repairs/$pendingId/start" @{} $tWx
        Check '维修开始维修' ($r.code -eq 200)
        $r = Invoke-Api PUT "/api/repairs/$pendingId/finish" @{ repairResult = '更换垫圈完成'; material = '垫圈x1' } $tWx
        Check '维修提交完成(2->3)' ($r.code -eq 200)
        $r = Invoke-Api PUT "/api/repairs/$pendingId/accept" @{} $tStu
        Check '学生验收(3->4)' ($r.code -eq 200)
        $r = Invoke-Api GET "/api/repairs/$pendingId/logs" $null $tStu
        Check '工单日志可追溯' ($r.code -eq 200 -and $r.data.Count -ge 5)
    } else { Check '新工单已派给维修工' $false }
} else { Check '维修工拿到新工单' $false }

Write-Host '==== 5. 卫生/统计(宿管限本楼栋) ===='
$r = Invoke-Api POST '/api/healths' @{ roomId = 1; score = 90; remark = '联调测试检查'; checkTime = '2026-12-16 10:00:00' } $tSuguan
Check '宿管录入卫生检查' ($r.code -eq 200)
$r = Invoke-Api GET '/api/healths/stats' $null $tSuguan
Check '卫生统计' ($r.code -eq 200 -and $r.data.avgScore -ne $null)
$r = Invoke-Api GET '/api/stats/overview' $null $tSuguan
Check '宿管统计总览(仅本楼栋)' ($r.code -eq 200 -and $r.data.buildingCount -eq 1)
$r = Invoke-Api GET '/api/stats/occupancy' $null $tSuguan
Check '宿管楼栋入住率(1条)' ($r.code -eq 200 -and $r.data.Count -eq 1)
$r = Invoke-Api GET '/api/stats/repair-type' $null $tSuguan
Check '报修类型占比' ($r.code -eq 200)
$r = Invoke-Api GET '/api/stats/health-trend' $null $tSuguan
Check '卫生趋势' ($r.code -eq 200)

Write-Host '==== 5.5 宿管楼栋数据隔离 ===='
$r = Invoke-Api GET '/api/buildings' $null $tSuguan
Check '宿管仅见本楼栋(1条)' ($r.code -eq 200 -and $r.data.Count -eq 1 -and $r.data[0].buildingId -eq 1)
$r = Invoke-Api GET '/api/rooms/all' $null $tSuguan
Check '宿管仅见本楼栋宿舍(10间)' ($r.code -eq 200 -and $r.data.Count -eq 10)
$r = Invoke-Api GET '/api/rooms/all' $null $tSuguan2
Check '宿管2仅见2号楼宿舍(10间)' ($r.code -eq 200 -and $r.data.Count -eq 10)
$r = Invoke-Api GET '/api/rooms/all' $null $tAdmin
Check '管理员可见全部宿舍(30间)' ($r.code -eq 200 -and $r.data.Count -eq 30)
$r = Invoke-Api POST '/api/healths' @{ roomId = 21; score = 80; remark = '越权测试'; checkTime = '2026-12-16 11:00:00' } $tSuguan
Check '宿管越楼栋录卫生被拒' ($r.code -ne 200)
$r = Invoke-Api GET '/api/repairs?pageNum=1&pageSize=100' $null $tSuguan
$isoOk = ($r.code -eq 200)
if ($isoOk) { $isoOk = ($r.data.list | Where-Object { $_.buildingName -and $_.buildingName -ne '1号楼' }).Count -eq 0 }
Check '宿管工单列表无其他楼栋' $isoOk
$r = Invoke-Api PUT '/api/repairs/5/audit' @{ pass = $true; remark = '越权审核测试' } $tSuguan
Check '宿管越楼栋审核工单被拒' ($r.code -ne 200)
$r = Invoke-Api GET '/api/healths?pageNum=1&pageSize=100' $null $tSuguan
$hOk = ($r.code -eq 200)
if ($hOk) { $hOk = ($r.data.list | Where-Object { $_.buildingId -ne 1 }).Count -eq 0 }
Check '宿管卫生记录仅本楼栋' $hOk

Write-Host '==== 6. 辅导员数据范围 ===='
$r = Invoke-Api GET '/api/students?pageNum=1&pageSize=100' $null $tFu
$classOk = ($r.code -eq 200)
if ($classOk) { $classOk = ($r.data.list | Where-Object { $_.className -eq '软件2101' }).Count -eq 0 }
Check '辅导员仅见管辖班级(无软件2101)' $classOk
$r = Invoke-Api GET '/api/repairs?pageNum=1&pageSize=100' $null $tFu
$fuOk = ($r.code -eq 200)
if ($fuOk -and $r.data.list.Count -gt 0) {
    $fuOk = ($r.data.list | Where-Object { $_.reporterName -eq '周九' }).Count -eq 0
}
Check '辅导员仅见本班工单(无软件班周九)' $fuOk

Write-Host '==== 6.5 辅导员重置学生密码 ===='
$r = Invoke-Api PUT '/api/users/reset-student-password/17' @{} $tFu
Check '辅导员重置非管辖班学生被拒' ($r.code -ne 200)
$r = Invoke-Api PUT '/api/users/reset-student-password/1' @{} $tFu
Check '辅导员重置管辖班学生密码' ($r.code -eq 200)
$r = Invoke-Api POST '/api/auth/login' @{ username = 'stu20210101'; password = '123456' }
Check '重置后学生密码123456可登录' ($r.code -eq 200)

Write-Host '==== 7. 管理员用户管理 + 越权拦截 ===='
$r = Invoke-Api GET '/api/users?pageNum=1&pageSize=10' $null $tAdmin
Check '管理员查用户列表' ($r.code -eq 200 -and $r.data.list.Count -ge 10)
$r = Invoke-Api GET '/api/users?pageNum=1&pageSize=50' $null $tAdmin
$sg = $null
if ($r.code -eq 200) { $sg = $r.data.list | Where-Object { $_.username -eq 'suguan' } | Select-Object -First 1 }
Check '用户列表含宿管楼栋信息' ($r.code -eq 200 -and $sg -and $sg.buildingId -eq 1 -and $sg.buildingName -eq '1号楼')
$r = Invoke-Api GET '/api/roles' $null $tAdmin
Check '管理员查角色列表' ($r.code -eq 200 -and $r.data.Count -eq 5)
$r = Invoke-Api GET '/api/users?pageNum=1&pageSize=10' $null $tStu
Check '学生越权访问用户管理被拒403' ($r.code -eq 403)
$r = Invoke-Api GET '/api/users?pageNum=1&pageSize=10' $null $tSuguan
Check '宿管越权访问用户管理被拒403' ($r.code -eq 403)
$r = Invoke-Api PUT '/api/users/reset-student-password/1' @{} $tSuguan
Check '宿管越权重置学生密码被拒403' ($r.code -eq 403)
$r = Invoke-Api GET '/api/repairs?pageNum=1&pageSize=10' $null $tWx
Check '维修越权查看全部工单被拒403' ($r.code -eq 403)
$r = Invoke-Api POST '/api/repairs' @{ faultType='水电故障'; description='x' } $tWx
Check '维修越权提交报修被拒403' ($r.code -eq 403)
$r = Invoke-Api GET '/api/repairs?pageNum=1&pageSize=10' $null $tStu
Check '学生越权查看全部工单被拒403' ($r.code -eq 403)

Write-Host '==== 8. 住宿管理 ===='
$r = Invoke-Api GET '/api/students?pageNum=1&pageSize=100&onlyNoRoom=true' $null $tSuguan
Check '宿管查未入住学生(可办理入住)' ($r.code -eq 200 -and $r.data.list.Count -ge 5)
$r = Invoke-Api POST '/api/stay/checkin' @{ studentId = 7; roomId = 3 } $tSuguan
Check '办理入住(学生7->103本楼栋)' ($r.code -eq 200)
$r = Invoke-Api POST '/api/stay/checkin' @{ studentId = 8; roomId = 13 } $tSuguan
Check '宿管越楼栋办理入住被拒' ($r.code -ne 200)
$r = Invoke-Api POST '/api/stay/checkout' @{ studentId = 7 } $tSuguan
Check '办理退宿(学生7离开)' ($r.code -eq 200)
$r = Invoke-Api GET '/api/stay/applies?pageNum=1&pageSize=10' $null $tSuguan
Check '宿管查待审核住宿申请(本楼栋)' ($r.code -eq 200 -and $r.data.list.Count -ge 1)

Write-Host ''
Write-Host "================ 结果: PASS $script:Pass / FAIL $script:Fail ================" -ForegroundColor Cyan
if ($script:Fail -gt 0) {
    Write-Host '失败项:' -ForegroundColor Red
    $script:FailList | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    exit 1
} else {
    Write-Host '全部通过!' -ForegroundColor Green
    exit 0
}
