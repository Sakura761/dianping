--参数列表
--1.1.优惠券id
local voucherId = ARGV[1]
--1.2.用户id
local userId = ARGV[2]
-- 2.数据key
local stockKey = 'seckill:stock:' .. voucherId
-- 2.2订单key
local orderKey = 'seckill:order:' .. voucherId
--3.1.库存是否充足
if (tonumber(redis.call('get', stockKey)) <= 0) then
    return 1
end
--3.2.用户是否下单
if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end
--4.扣减库存
redis.call('incrby', stockKey, -1)
--5.下单
redis.call('sadd', orderKey, userId)
--6.返回结果
return 0