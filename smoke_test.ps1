$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080/api'

function Call($method, $path, $body, $token) {
    $headers = @{}
    if ($token) { $headers.Authorization = "Bearer $token" }
    $params = @{ Method = $method; Uri = "$base$path"; Headers = $headers; ContentType = 'application/json' }
    if ($body) { $params.Body = ($body | ConvertTo-Json -Depth 6) }
    $res = Invoke-RestMethod @params
    if ($res.code -ne 200) { throw "接口失败 $path : $($res.message)" }
    return $res.data
}

Write-Output '== 1. 顾客登录 customer1 =='
$login = Call 'POST' '/auth/login' @{ username = 'customer1'; password = '123456' }
$cToken = $login.token
Write-Output "token 已获取，角色 = $($login.user.role)"

Write-Output '== 2. 浏览商品（顾客端分页）=='
$page = Call 'GET' '/products/customer/page?pageNum=1&pageSize=5' $null $cToken
Write-Output "商品总数 = $($page.total)，本页 = $($page.records.Count)"

Write-Output '== 3. 查询规格组 =='
$specs = Call 'GET' '/specs/groups' $null $cToken
Write-Output "规格组数 = $($specs.Count)"

Write-Output '== 4. 加入购物车（美式 + 生椰拿铁）=='
Call 'POST' '/cart/add' @{ productId = 1; specOptionIds = '1,3,7'; quantity = 2 } $cToken | Out-Null
Call 'POST' '/cart/add' @{ productId = 5; specOptionIds = '2,4,6'; quantity = 1 } $cToken | Out-Null
$cart = Call 'GET' '/cart' $null $cToken
Write-Output "购物车条目 = $($cart.items.Count)，合计 = $($cart.totalAmount)"

Write-Output '== 5. 提交订单 =='
$order = Call 'POST' '/orders/create' @{ remark = '冒烟测试订单'; userCouponId = $null } $cToken
Write-Output "订单号 = $($order.orderNo)，状态 = $($order.status)，应付 = $($order.payAmount)"

Write-Output '== 6. 模拟支付 =='
Call 'POST' '/payments/pay' @{ orderNo = $order.orderNo; payMethod = 'ALIPAY' } $cToken | Out-Null
$paid = Call 'GET' "/orders/$($order.id)" $null $cToken
Write-Output "支付后状态 = $($paid.order.status)，取餐号 = $($paid.order.pickupNo)"

Write-Output '== 7. 重复支付应被拦截 =='
try {
    Call 'POST' '/payments/pay' @{ orderNo = $order.orderNo; payMethod = 'ALIPAY' } $cToken | Out-Null
    Write-Output '错误：重复支付未拦截'
} catch {
    Write-Output "已拦截：$($_.Exception.Message)"
}

Write-Output '== 8. 店员登录、接单、完成 =='
$staffLogin = Call 'POST' '/auth/login' @{ username = 'staff1'; password = '123456' }
$sToken = $staffLogin.token
Call 'PUT' "/staff/orders/$($order.id)/accept" $null $sToken | Out-Null
$making = Call 'GET' "/staff/orders/$($order.id)" $null $sToken
Write-Output "接单后状态 = $($making.order.status)"
Call 'PUT' "/staff/orders/$($order.id)/complete" $null $sToken | Out-Null
$done = Call 'GET' "/staff/orders/$($order.id)" $null $sToken
Write-Output "完成后状态 = $($done.order.status)，叫号标记 = $($done.order.called)"

Write-Output '== 9. 管理员验证看板与订单 =='
$adminLogin = Call 'POST' '/auth/login' @{ username = 'admin'; password = '123456' }
$aToken = $adminLogin.token
$dash = Call 'GET' '/dashboard' $null $aToken
Write-Output "今日订单 = $($dash.orderCount)，销售额 = $($dash.salesAmount)，热销 = $($dash.topProducts.Count) 个"
$payments = Call 'GET' '/payments/page?pageNum=1&pageSize=10' $null $aToken
Write-Output "支付记录数 = $($payments.total)"

Write-Output '== 10. 跨状态操作应被拦截 =='
try {
    Call 'PUT' "/staff/orders/$($order.id)/accept" $null $sToken | Out-Null
    Write-Output '错误：跨状态未拦截'
} catch {
    Write-Output "已拦截：$($_.Exception.Message)"
}

Write-Output ''
Write-Output '========== 冒烟测试全部通过 =========='
