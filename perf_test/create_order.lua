local math = require("math")

local productIds = {
   "prod0000000000000004",
   "prod0000000000000005",
   "prod0000000000000006",
   "prod0000000000000007",
   "prod0000000000000008"
}

request = function()
   local path = "/api/orders"
   local customerId = "customer_" .. tostring(math.random(1, 10000))
   
   local productId = productIds[math.random(1, #productIds)]
   local quantity = math.random(1, 5)
   
   local body = string.format('{"customerId":"%s","items":[{"productId":"%s","quantity":%d}]}', customerId, productId, quantity)
   
   local headers = {}
   headers["Content-Type"] = "application/json"
   
   return wrk.format("POST", path, headers, body)
end
